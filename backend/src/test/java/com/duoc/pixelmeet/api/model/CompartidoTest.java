package com.duoc.pixelmeet.api.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que un evento compartido conserve el canal, el usuario y el mensaje. */
class CompartidoTest {

    @Test
    void conservaLosDatosDelCompartido() {
        // Arrange
        Evento evento = new Evento();
        Usuario usuario = new Usuario("gamer2", "gamer2@pixelmeet.cl", "hash", "Diego", "diegomz");
        LocalDateTime ahora = LocalDateTime.of(2026, 11, 1, 12, 0);

        // Act
        Compartido c = new Compartido(evento, usuario, CanalCompartir.SITIO, "Vamos todos", ahora);

        // Assert
        assertThat(c.getId()).isNull();
        assertThat(c.getEvento()).isSameAs(evento);
        assertThat(c.getUsuario()).isSameAs(usuario);
        assertThat(c.getCanal()).isEqualTo(CanalCompartir.SITIO);
        assertThat(c.getMensaje()).isEqualTo("Vamos todos");
        assertThat(c.getCreadoEn()).isEqualTo(ahora);
        assertThat(new Compartido().getCanal()).isNull();
    }
}
