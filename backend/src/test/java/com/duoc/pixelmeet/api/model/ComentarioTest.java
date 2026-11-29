package com.duoc.pixelmeet.api.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que un comentario conserve su evento, autor, texto y fecha. */
class ComentarioTest {

    @Test
    void conservaLosDatosDelComentario() {
        // Arrange
        Evento evento = new Evento();
        Usuario autor = new Usuario("gamer1", "gamer1@pixelmeet.cl", "hash", "Camila", "camirojas");
        LocalDateTime ahora = LocalDateTime.of(2026, 11, 1, 12, 0);

        // Act
        Comentario c = new Comentario(evento, autor, "<b>Nos vemos</b>", ahora);

        // Assert
        assertThat(c.getId()).isNull();
        assertThat(c.getEvento()).isSameAs(evento);
        assertThat(c.getAutor()).isSameAs(autor);
        assertThat(c.getTexto()).isEqualTo("<b>Nos vemos</b>");
        assertThat(c.getCreadoEn()).isEqualTo(ahora);
        assertThat(new Comentario().getTexto()).isNull();
    }
}
