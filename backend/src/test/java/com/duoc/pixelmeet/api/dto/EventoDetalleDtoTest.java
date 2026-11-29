package com.duoc.pixelmeet.api.dto;

import com.duoc.pixelmeet.api.model.Evento;
import com.duoc.pixelmeet.api.model.Modalidad;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Valida la conversion de un Evento a su detalle completo. */
class EventoDetalleDtoTest {

    @Test
    void desdeCopiaTodosLosCamposYUnaListaInmutableDeFotos() {
        // Arrange
        LocalDateTime fecha = LocalDateTime.of(2026, 12, 20, 18, 0);
        Evento evento = new Evento("Copa Andina", "Valorant", "Torneo", Modalidad.PRESENCIAL, "Chile", "Santiago",
                fecha, "Resumen del torneo", "Descripcion del torneo", "Liga Sur", "Ser mayor de edad",
                "Formulario web", "Gratis")
                .ubicacion("Movistar Arena").enlaceAcceso("https://twitch.tv/copa").cupos(64)
                .interesados(120).destacado(true).fotos("a.svg", "b.svg");

        // Act
        EventoDetalleDto dto = EventoDetalleDto.desde(evento);

        // Assert
        assertThat(dto.nombre()).isEqualTo("Copa Andina");
        assertThat(dto.videojuego()).isEqualTo("Valorant");
        assertThat(dto.tipo()).isEqualTo("Torneo");
        assertThat(dto.modalidad()).isEqualTo(Modalidad.PRESENCIAL);
        assertThat(dto.pais()).isEqualTo("Chile");
        assertThat(dto.ciudad()).isEqualTo("Santiago");
        assertThat(dto.fechaHora()).isEqualTo(fecha);
        assertThat(dto.resumen()).isEqualTo("Resumen del torneo");
        assertThat(dto.descripcion()).isEqualTo("Descripcion del torneo");
        assertThat(dto.ubicacion()).isEqualTo("Movistar Arena");
        assertThat(dto.enlaceAcceso()).isEqualTo("https://twitch.tv/copa");
        assertThat(dto.organizador()).isEqualTo("Liga Sur");
        assertThat(dto.requisitos()).isEqualTo("Ser mayor de edad");
        assertThat(dto.inscripcion()).isEqualTo("Formulario web");
        assertThat(dto.precio()).isEqualTo("Gratis");
        assertThat(dto.cupos()).isEqualTo(64);
        assertThat(dto.interesados()).isEqualTo(120);
        assertThat(dto.destacado()).isTrue();
        assertThat(dto.fotos()).containsExactly("a.svg", "b.svg");
        assertThatThrownBy(() -> dto.fotos().add("c.svg")).isInstanceOf(UnsupportedOperationException.class);
    }
}
