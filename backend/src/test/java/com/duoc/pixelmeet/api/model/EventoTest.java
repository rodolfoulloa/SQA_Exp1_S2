package com.duoc.pixelmeet.api.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida la creacion de un evento y sus setters fluidos. */
class EventoTest {

    @Test
    void losSettersFluidosAsignanLosCamposOpcionales() {
        // Arrange
        LocalDateTime fecha = LocalDateTime.of(2026, 12, 20, 18, 0);
        LocalDateTime publicado = LocalDateTime.of(2026, 11, 1, 12, 0);
        Usuario autor = new Usuario("gamer1", "gamer1@pixelmeet.cl", "hash", "Camila", "camirojas");
        Evento evento = new Evento("Copa", "Valorant", "Torneo", Modalidad.ONLINE, "Chile", "Santiago", fecha,
                "Resumen", "Descripcion", "Liga Sur", "Ninguno", "Formulario", "Gratis");

        // Act
        Evento resultado = evento.ubicacion("Arena").enlaceAcceso("https://twitch.tv/copa").cupos(32)
                .interesados(10).destacado(true).publicadoEn(publicado).publicadoPor(autor)
                .fotos("a.svg", "b.svg");

        // Assert
        assertThat(resultado).isSameAs(evento);
        assertThat(evento.getId()).isNull();
        assertThat(evento.getNombre()).isEqualTo("Copa");
        assertThat(evento.getVideojuego()).isEqualTo("Valorant");
        assertThat(evento.getTipo()).isEqualTo("Torneo");
        assertThat(evento.getModalidad()).isEqualTo(Modalidad.ONLINE);
        assertThat(evento.getPais()).isEqualTo("Chile");
        assertThat(evento.getCiudad()).isEqualTo("Santiago");
        assertThat(evento.getFechaHora()).isEqualTo(fecha);
        assertThat(evento.getResumen()).isEqualTo("Resumen");
        assertThat(evento.getDescripcion()).isEqualTo("Descripcion");
        assertThat(evento.getOrganizador()).isEqualTo("Liga Sur");
        assertThat(evento.getRequisitos()).isEqualTo("Ninguno");
        assertThat(evento.getInscripcion()).isEqualTo("Formulario");
        assertThat(evento.getPrecio()).isEqualTo("Gratis");
        assertThat(evento.getUbicacion()).isEqualTo("Arena");
        assertThat(evento.getEnlaceAcceso()).isEqualTo("https://twitch.tv/copa");
        assertThat(evento.getCupos()).isEqualTo(32);
        assertThat(evento.getInteresados()).isEqualTo(10);
        assertThat(evento.isDestacado()).isTrue();
        assertThat(evento.getPublicadoEn()).isEqualTo(publicado);
        assertThat(evento.getPublicadoPor()).isSameAs(autor);
        assertThat(evento.getFotos()).containsExactly("a.svg", "b.svg");
    }

    @Test
    void unEventoNuevoQuedaPublicadoAhoraYSinFotos() {
        // Arrange
        LocalDateTime antes = LocalDateTime.now();

        // Act
        Evento evento = new Evento("Meetup", "Tekken 8", "Meetup", Modalidad.PRESENCIAL, "Chile", "Santiago",
                antes.plusDays(5), "Resumen", "Descripcion", "Club", "Ninguno", "En el lugar", "Gratis");

        // Assert
        assertThat(evento.getPublicadoEn()).isAfterOrEqualTo(antes);
        assertThat(evento.getFotos()).isEmpty();
        assertThat(evento.getPublicadoPor()).isNull();
        assertThat(new Evento().getFotos()).isEmpty();
    }
}
