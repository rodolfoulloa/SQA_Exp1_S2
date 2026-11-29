package com.duoc.pixelmeet.api.dto;

import com.duoc.pixelmeet.api.model.Evento;
import com.duoc.pixelmeet.api.model.Modalidad;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida el resumen publico de un evento y la eleccion de su portada. */
class EventoResumenDtoTest {

    private static Evento evento() {
        return new Evento("LAN Party", "Counter-Strike 2", "LAN Party", Modalidad.PRESENCIAL, "Chile",
                "Valparaiso", LocalDateTime.of(2026, 12, 5, 10, 0), "Resumen LAN", "Descripcion LAN",
                "Club LAN", "Traer PC", "En el lugar", "$5.000").interesados(30);
    }

    @Test
    void laPortadaEsLaPrimeraFoto() {
        // Arrange
        Evento e = evento().fotos("lan-1.svg", "lan-2.svg");

        // Act
        EventoResumenDto dto = EventoResumenDto.desde(e);

        // Assert
        assertThat(dto.portada()).isEqualTo("lan-1.svg");
        assertThat(dto.nombre()).isEqualTo("LAN Party");
        assertThat(dto.ciudad()).isEqualTo("Valparaiso");
        assertThat(dto.precio()).isEqualTo("$5.000");
        assertThat(dto.interesados()).isEqualTo(30);
        assertThat(dto.destacado()).isFalse();
    }

    @Test
    void sinFotosNoHayPortada() {
        // Arrange
        Evento e = evento();

        // Act
        EventoResumenDto dto = EventoResumenDto.desde(e);

        // Assert
        assertThat(dto.portada()).isNull();
    }
}
