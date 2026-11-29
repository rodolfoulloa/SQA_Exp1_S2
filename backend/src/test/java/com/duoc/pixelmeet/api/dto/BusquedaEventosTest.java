package com.duoc.pixelmeet.api.dto;

import com.duoc.pixelmeet.api.model.Modalidad;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que los criterios de busqueda conserven sus valores y se comparen por contenido. */
class BusquedaEventosTest {

    @Test
    void conservaLosCriteriosYSeComparaPorValor() {
        // Arrange
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 31);

        // Act
        BusquedaEventos a = new BusquedaEventos("copa", "Valorant", "Torneo", "Chile", "Santiago", desde, hasta,
                Modalidad.ONLINE);
        BusquedaEventos b = new BusquedaEventos("copa", "Valorant", "Torneo", "Chile", "Santiago", desde, hasta,
                Modalidad.ONLINE);

        // Assert
        assertThat(a.nombre()).isEqualTo("copa");
        assertThat(a.videojuego()).isEqualTo("Valorant");
        assertThat(a.tipo()).isEqualTo("Torneo");
        assertThat(a.pais()).isEqualTo("Chile");
        assertThat(a.ciudad()).isEqualTo("Santiago");
        assertThat(a.desde()).isEqualTo(desde);
        assertThat(a.hasta()).isEqualTo(hasta);
        assertThat(a.modalidad()).isEqualTo(Modalidad.ONLINE);
        assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
    }
}
