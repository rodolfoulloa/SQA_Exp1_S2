package com.duoc.pixelmeet.api.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que un reporte conserve el comentario, quien reporta, el motivo y la fecha. */
class ReporteComentarioTest {

    @Test
    void conservaLosDatosDelReporte() {
        // Arrange
        Usuario autor = new Usuario("gamer1", "gamer1@pixelmeet.cl", "hash", "Camila", "camirojas");
        Usuario denunciante = new Usuario("gamer2", "gamer2@pixelmeet.cl", "hash", "Diego", "diegomz");
        Comentario comentario = new Comentario(new Evento(), autor, "Texto", LocalDateTime.of(2026, 11, 1, 10, 0));
        LocalDateTime ahora = LocalDateTime.of(2026, 11, 1, 12, 0);

        // Act
        ReporteComentario r = new ReporteComentario(comentario, denunciante, MotivoReporte.OFENSIVO, ahora);

        // Assert
        assertThat(r.getId()).isNull();
        assertThat(r.getComentario()).isSameAs(comentario);
        assertThat(r.getUsuario()).isSameAs(denunciante);
        assertThat(r.getMotivo()).isEqualTo(MotivoReporte.OFENSIVO);
        assertThat(r.getCreadoEn()).isEqualTo(ahora);
        assertThat(new ReporteComentario().getMotivo()).isNull();
    }
}
