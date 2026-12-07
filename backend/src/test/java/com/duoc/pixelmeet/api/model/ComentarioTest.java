package com.duoc.pixelmeet.api.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que un comentario conserve sus datos y los cambios de su estado de moderacion. */
class ComentarioTest {

    private final Evento evento = new Evento();
    private final Usuario autor = new Usuario("gamer1", "gamer1@pixelmeet.cl", "hash", "Camila", "camirojas");
    private final LocalDateTime ahora = LocalDateTime.of(2026, 11, 1, 12, 0);

    @Test
    void conservaLosDatosDelComentario() {
        // Arrange
        String texto = "<b>Nos vemos</b>";

        // Act
        Comentario c = new Comentario(evento, autor, texto, ahora);

        // Assert
        assertThat(c.getId()).isNull();
        assertThat(c.getEvento()).isSameAs(evento);
        assertThat(c.getAutor()).isSameAs(autor);
        assertThat(c.getTexto()).isEqualTo("<b>Nos vemos</b>");
        assertThat(c.getCreadoEn()).isEqualTo(ahora);
        assertThat(new Comentario().getTexto()).isNull();
    }

    @Test
    void unComentarioNuevoQuedaPublicadoYSinModeracion() {
        // Arrange / Act
        Comentario c = new Comentario(evento, autor, "Hola", ahora);

        // Assert
        assertThat(c.getEstado()).isEqualTo(EstadoComentario.PUBLICADO);
        assertThat(c.estaPublicado()).isTrue();
        assertThat(c.getMotivoRevision()).isNull();
        assertThat(c.getModeradoPor()).isNull();
        assertThat(c.getModeradoEn()).isNull();
        assertThat(c.getMotivoModeracion()).isNull();
        assertThat(new Comentario().getEstado()).isEqualTo(EstadoComentario.PUBLICADO);
    }

    @Test
    void enviarARevisionLoOcultaYGuardaElMotivo() {
        // Arrange
        Comentario c = new Comentario(evento, autor, "Texto dudoso", ahora);

        // Act
        c.enviarARevision("Reportado por 3 usuarios");

        // Assert
        assertThat(c.getEstado()).isEqualTo(EstadoComentario.EN_REVISION);
        assertThat(c.estaPublicado()).isFalse();
        assertThat(c.getMotivoRevision()).isEqualTo("Reportado por 3 usuarios");
    }

    @Test
    void moderarRegistraLaDecisionDelAdministrador() {
        // Arrange
        Usuario admin = new Usuario("admin", "admin@pixelmeet.cl", "hash", "Admin", "admin_pm");
        Comentario c = new Comentario(evento, autor, "Texto dudoso", ahora);
        c.enviarARevision("Filtro automático: lenguaje ofensivo");

        // Act
        c.moderar(EstadoComentario.RECHAZADO, admin, "Insulto", ahora.plusHours(1));

        // Assert
        assertThat(c.getEstado()).isEqualTo(EstadoComentario.RECHAZADO);
        assertThat(c.estaPublicado()).isFalse();
        assertThat(c.getModeradoPor()).isSameAs(admin);
        assertThat(c.getModeradoEn()).isEqualTo(ahora.plusHours(1));
        assertThat(c.getMotivoModeracion()).isEqualTo("Insulto");
        assertThat(c.getMotivoRevision()).isEqualTo("Filtro automático: lenguaje ofensivo");
    }

    @Test
    void aprobarloLoVuelveAPublicar() {
        // Arrange
        Usuario admin = new Usuario("admin", "admin@pixelmeet.cl", "hash", "Admin", "admin_pm");
        Comentario c = new Comentario(evento, autor, "Texto", ahora);
        c.enviarARevision("Reportado por 3 usuarios");

        // Act
        c.moderar(EstadoComentario.PUBLICADO, admin, null, ahora);

        // Assert
        assertThat(c.estaPublicado()).isTrue();
        assertThat(c.getMotivoModeracion()).isNull();
    }
}
