package com.duoc.pixelmeet.api.repository;

import com.duoc.pixelmeet.api.model.Comentario;
import com.duoc.pixelmeet.api.model.EstadoComentario;
import com.duoc.pixelmeet.api.model.Evento;
import com.duoc.pixelmeet.api.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida las consultas de comentarios: ultimos primero, autoria, visibilidad segun moderacion y conteos. */
class ComentarioRepositoryTest extends RepositorioTestBase {

    private static final LocalDateTime HOY = LocalDateTime.of(2026, 11, 1, 12, 0);

    @Autowired
    private ComentarioRepository comentarios;

    private Comentario comentario(Evento evento, Usuario autor, String texto, LocalDateTime cuando,
                                  EstadoComentario estado) {
        Comentario c = new Comentario(evento, autor, texto, cuando);
        if (estado == EstadoComentario.EN_REVISION) {
            c.enviarARevision("Filtro automatico: lenguaje ofensivo");
        } else if (estado == EstadoComentario.RECHAZADO) {
            c.moderar(EstadoComentario.RECHAZADO, null, "Insulto", cuando);
        }
        return em.persist(c);
    }

    @Test
    void consultasDeComentariosPorEventoYAutor() {
        // Arrange
        Usuario autor = usuario("autor", "autor_gamer");
        Usuario lector = usuario("lector", "lector_gamer");
        Evento evento = evento("Copa", HOY.plusDays(5), autor);
        Evento otro = evento("Otro", HOY.plusDays(6), autor);
        em.persist(new Comentario(evento, autor, "Primero", HOY.minusHours(2)));
        Comentario ultimo = em.persist(new Comentario(evento, autor, "Ultimo", HOY));
        em.persist(new Comentario(otro, autor, "De otro evento", HOY));
        em.flush();

        // Act
        List<Comentario> delEvento = comentarios.findTop50ByEventoIdOrderByCreadoEnDesc(evento.getId());

        // Assert
        assertThat(delEvento).extracting(Comentario::getTexto).containsExactly("Ultimo", "Primero");
        assertThat(comentarios.findByIdAndEventoId(ultimo.getId(), evento.getId())).containsSame(ultimo);
        assertThat(comentarios.findByIdAndEventoId(ultimo.getId(), otro.getId())).isEmpty();
        assertThat(comentarios.existsByAutorId(autor.getId())).isTrue();
        assertThat(comentarios.existsByAutorId(lector.getId())).isFalse();
    }

    @Test
    void visiblesParaMuestraLosPublicadosYSoloLosPropiosEnRevision() {
        // Arrange
        Usuario autor = usuario("autor", "autor_gamer");
        Usuario lector = usuario("lector", "lector_gamer");
        Evento evento = evento("Copa", HOY.plusDays(5), autor);
        Evento otro = evento("Otro", HOY.plusDays(6), autor);
        comentario(evento, lector, "Publicado", HOY.minusHours(3), EstadoComentario.PUBLICADO);
        comentario(evento, autor, "En revision del autor", HOY.minusHours(2), EstadoComentario.EN_REVISION);
        comentario(evento, autor, "Rechazado del autor", HOY.minusHours(1), EstadoComentario.RECHAZADO);
        comentario(evento, lector, "En revision del lector", HOY, EstadoComentario.EN_REVISION);
        comentario(otro, autor, "De otro evento", HOY, EstadoComentario.PUBLICADO);
        em.flush();

        // Act
        List<Comentario> paraAutor = comentarios.visiblesPara(evento.getId(), autor.getId(), PageRequest.of(0, 50));
        List<Comentario> paraLector = comentarios.visiblesPara(evento.getId(), lector.getId(), PageRequest.of(0, 50));

        // Assert
        assertThat(paraAutor).extracting(Comentario::getTexto)
                .containsExactly("En revision del autor", "Publicado");
        assertThat(paraLector).extracting(Comentario::getTexto)
                .containsExactly("En revision del lector", "Publicado");
        assertThat(comentarios.visiblesPara(evento.getId(), lector.getId(), PageRequest.of(0, 1)))
                .extracting(Comentario::getTexto).containsExactly("En revision del lector");
    }

    @Test
    void buscaPorEstadoDelMasNuevoAlMasAntiguoYCuentaPorEstado() {
        // Arrange
        Usuario autor = usuario("autor", "autor_gamer");
        Evento evento = evento("Copa", HOY.plusDays(5), autor);
        comentario(evento, autor, "Revision antigua", HOY.minusDays(1), EstadoComentario.EN_REVISION);
        comentario(evento, autor, "Revision nueva", HOY, EstadoComentario.EN_REVISION);
        comentario(evento, autor, "Publicado", HOY, EstadoComentario.PUBLICADO);
        em.flush();

        // Act
        List<Comentario> enRevision = comentarios.findByEstadoOrderByCreadoEnDesc(EstadoComentario.EN_REVISION,
                PageRequest.of(0, 100));

        // Assert
        assertThat(enRevision).extracting(Comentario::getTexto).containsExactly("Revision nueva", "Revision antigua");
        assertThat(comentarios.countByEstado(EstadoComentario.EN_REVISION)).isEqualTo(2);
        assertThat(comentarios.countByEstado(EstadoComentario.PUBLICADO)).isEqualTo(1);
        assertThat(comentarios.countByEstado(EstadoComentario.RECHAZADO)).isZero();
    }
}
