package com.duoc.pixelmeet.api.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida las fabricas de fotos y videos de un evento. */
class MediaEventoTest {

    private final Evento evento = new Evento();
    private final Usuario usuario = new Usuario("gamer1", "gamer1@pixelmeet.cl", "hash", "Camila", "camirojas");
    private final LocalDateTime ahora = LocalDateTime.of(2026, 11, 1, 12, 0);

    @Test
    void fotoGuardaArchivoYTipoDeContenido() {
        // Arrange
        String archivo = "0f8fad5b-d9cb-469f-a165-70867728950e.png";

        // Act
        MediaEvento m = MediaEvento.foto(evento, usuario, archivo, "image/png", ahora);

        // Assert
        assertThat(m.getTipo()).isEqualTo(TipoMedia.FOTO);
        assertThat(m.getArchivo()).isEqualTo(archivo);
        assertThat(m.getContentType()).isEqualTo("image/png");
        assertThat(m.getPlataforma()).isNull();
        assertThat(m.getVideoId()).isNull();
        assertThat(m.getEvento()).isSameAs(evento);
        assertThat(m.getSubidoPor()).isSameAs(usuario);
        assertThat(m.getCreadoEn()).isEqualTo(ahora);
        assertThat(m.getId()).isNull();
    }

    @Test
    void videoGuardaSoloPlataformaEIdentificador() {
        // Arrange
        String videoId = "dQw4w9WgXcQ";

        // Act
        MediaEvento m = MediaEvento.video(evento, usuario, "YOUTUBE", videoId, ahora);

        // Assert
        assertThat(m.getTipo()).isEqualTo(TipoMedia.VIDEO);
        assertThat(m.getPlataforma()).isEqualTo("YOUTUBE");
        assertThat(m.getVideoId()).isEqualTo(videoId);
        assertThat(m.getArchivo()).isNull();
        assertThat(m.getContentType()).isNull();
    }
}
