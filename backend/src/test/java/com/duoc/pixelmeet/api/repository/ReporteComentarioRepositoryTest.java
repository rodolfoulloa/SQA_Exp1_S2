package com.duoc.pixelmeet.api.repository;

import com.duoc.pixelmeet.api.model.Comentario;
import com.duoc.pixelmeet.api.model.Evento;
import com.duoc.pixelmeet.api.model.MotivoReporte;
import com.duoc.pixelmeet.api.model.ReporteComentario;
import com.duoc.pixelmeet.api.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Valida las consultas de reportes de comentarios: existencia, conteo, motivos, borrado y unicidad. */
class ReporteComentarioRepositoryTest extends RepositorioTestBase {

    private static final LocalDateTime HOY = LocalDateTime.of(2026, 11, 1, 12, 0);

    @Autowired
    private ReporteComentarioRepository reportes;

    @Test
    void consultasDeReportesPorComentarioYUsuario() {
        // Arrange
        Usuario autor = usuario("autor", "autor_gamer");
        Usuario uno = usuario("uno", "uno_gamer");
        Usuario dos = usuario("dos", "dos_gamer");
        Evento evento = evento("Copa", HOY.plusDays(5), autor);
        Comentario reportado = em.persist(new Comentario(evento, autor, "Ofensivo", HOY));
        Comentario limpio = em.persist(new Comentario(evento, autor, "Limpio", HOY));
        em.persist(new ReporteComentario(reportado, dos, MotivoReporte.SPAM, HOY.plusMinutes(5)));
        em.persist(new ReporteComentario(reportado, uno, MotivoReporte.OFENSIVO, HOY));
        em.flush();

        // Act
        long total = reportes.countByComentarioId(reportado.getId());

        // Assert
        assertThat(total).isEqualTo(2);
        assertThat(reportes.countByComentarioId(limpio.getId())).isZero();
        assertThat(reportes.existsByComentarioIdAndUsuarioId(reportado.getId(), uno.getId())).isTrue();
        assertThat(reportes.existsByComentarioIdAndUsuarioId(limpio.getId(), uno.getId())).isFalse();
        assertThat(reportes.existsByUsuarioId(dos.getId())).isTrue();
        assertThat(reportes.existsByUsuarioId(autor.getId())).isFalse();
        assertThat(reportes.motivos(reportado.getId())).containsExactly(MotivoReporte.OFENSIVO, MotivoReporte.SPAM);
        assertThat(reportes.motivos(limpio.getId())).isEmpty();
    }

    @Test
    void eliminarDelComentarioBorraSoloSusReportes() {
        // Arrange
        Usuario autor = usuario("autor", "autor_gamer");
        Usuario uno = usuario("uno", "uno_gamer");
        Evento evento = evento("Copa", HOY.plusDays(5), autor);
        Comentario a = em.persist(new Comentario(evento, autor, "A", HOY));
        Comentario b = em.persist(new Comentario(evento, autor, "B", HOY));
        em.persist(new ReporteComentario(a, uno, MotivoReporte.OFENSIVO, HOY));
        em.persist(new ReporteComentario(b, uno, MotivoReporte.ILEGAL, HOY));
        em.flush();

        // Act
        reportes.eliminarDelComentario(a.getId());

        // Assert
        assertThat(reportes.countByComentarioId(a.getId())).isZero();
        assertThat(reportes.countByComentarioId(b.getId())).isEqualTo(1);
    }

    @Test
    void unUsuarioNoPuedeReportarDosVecesElMismoComentario() {
        // Arrange
        Usuario autor = usuario("autor", "autor_gamer");
        Usuario uno = usuario("uno", "uno_gamer");
        Evento evento = evento("Copa", HOY.plusDays(5), autor);
        Comentario c = em.persist(new Comentario(evento, autor, "A", HOY));
        reportes.saveAndFlush(new ReporteComentario(c, uno, MotivoReporte.OFENSIVO, HOY));
        ReporteComentario repetido = new ReporteComentario(c, uno, MotivoReporte.SPAM, HOY);

        // Act / Assert
        assertThatThrownBy(() -> reportes.saveAndFlush(repetido))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
