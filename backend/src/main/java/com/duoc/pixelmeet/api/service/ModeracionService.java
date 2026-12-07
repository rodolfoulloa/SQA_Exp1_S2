package com.duoc.pixelmeet.api.service;

import com.duoc.pixelmeet.api.dto.ModeracionDtos.ComentarioModeracionDto;
import com.duoc.pixelmeet.api.dto.ModeracionDtos.PanelModeracionDto;
import com.duoc.pixelmeet.api.exception.RecursoNoEncontradoException;
import com.duoc.pixelmeet.api.model.Comentario;
import com.duoc.pixelmeet.api.model.EstadoComentario;
import com.duoc.pixelmeet.api.model.MotivoReporte;
import com.duoc.pixelmeet.api.model.Usuario;
import com.duoc.pixelmeet.api.repository.ComentarioRepository;
import com.duoc.pixelmeet.api.repository.ReporteComentarioRepository;
import com.duoc.pixelmeet.api.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * [Solo ADMIN] Gestion de la publicacion de comentarios, para evitar comentarios ofensivos o ilegales.
 * El administrador revisa los comentarios que el filtro automatico o los reportes dejaron en revision y decide:
 * aprobarlos (se publican y se descartan sus reportes) o rechazarlos (quedan ocultos). Tambien puede rechazar un
 * comentario ya publicado o volver a publicar uno rechazado. Cada decision queda registrada.
 */
@Service
public class ModeracionService {

    private static final Logger log = LoggerFactory.getLogger(ModeracionService.class);
    private static final int MAXIMO = 100;

    private final ComentarioRepository comentarios;
    private final ReporteComentarioRepository reportes;
    private final UsuarioRepository usuarios;
    private final Clock clock;

    public ModeracionService(ComentarioRepository comentarios, ReporteComentarioRepository reportes,
                             UsuarioRepository usuarios, Clock clock) {
        this.comentarios = comentarios;
        this.reportes = reportes;
        this.usuarios = usuarios;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PanelModeracionDto panel(EstadoComentario estado) {
        Map<String, Long> totales = new LinkedHashMap<>();
        for (EstadoComentario e : EstadoComentario.values()) {
            totales.put(e.name(), comentarios.countByEstado(e));
        }
        List<ComentarioModeracionDto> lista = comentarios
                .findByEstadoOrderByCreadoEnDesc(estado, PageRequest.of(0, MAXIMO)).stream()
                .map(this::dto).toList();
        return new PanelModeracionDto(estado.name(), totales, lista);
    }

    @Transactional
    public ComentarioModeracionDto aprobar(Long comentarioId, String adminActual, String motivo) {
        Comentario c = buscar(comentarioId);
        c.moderar(EstadoComentario.PUBLICADO, admin(adminActual), limpiar(motivo), LocalDateTime.now(clock));
        // Al aprobarlo se descartan los reportes: si vuelve a recibir reportes, se cuentan desde cero.
        reportes.eliminarDelComentario(comentarioId);
        log.info("Admin '{}' aprobó el comentario #{}", adminActual, comentarioId);
        return dto(c);
    }

    @Transactional
    public ComentarioModeracionDto rechazar(Long comentarioId, String adminActual, String motivo) {
        Comentario c = buscar(comentarioId);
        c.moderar(EstadoComentario.RECHAZADO, admin(adminActual), limpiar(motivo), LocalDateTime.now(clock));
        log.info("Admin '{}' rechazó el comentario #{}", adminActual, comentarioId);
        return dto(c);
    }

    private Comentario buscar(Long id) {
        return comentarios.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Comentario no encontrado"));
    }

    private Usuario admin(String username) {
        return usuarios.findByUsernameIgnoreCase(username).orElseThrow();
    }

    private static String limpiar(String motivo) {
        return motivo == null || motivo.isBlank() ? null : motivo.strip();
    }

    private ComentarioModeracionDto dto(Comentario c) {
        List<String> motivos = reportes.motivos(c.getId()).stream().map(MotivoReporte::getEtiqueta).toList();
        Usuario moderador = c.getModeradoPor();
        return new ComentarioModeracionDto(c.getId(), c.getEvento().getId(), c.getEvento().getNombre(),
                c.getAutor().getNombreUsuario(), c.getAutor().getUsername(), c.getTexto(), c.getCreadoEn(),
                c.getEstado().name(), c.getMotivoRevision(), motivos.size(), motivos,
                moderador == null ? null : moderador.getUsername(), c.getModeradoEn(), c.getMotivoModeracion());
    }
}
