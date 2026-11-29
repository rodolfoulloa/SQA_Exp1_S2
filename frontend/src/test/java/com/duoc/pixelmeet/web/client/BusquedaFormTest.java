package com.duoc.pixelmeet.web.client;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida la normalizacion de los filtros de busqueda de eventos. */
class BusquedaFormTest {

    @Test
    void losTextosSeRecortanYSeLimitanEnLargo() {
        // Arrange
        BusquedaForm f = new BusquedaForm();

        // Act
        f.setNombre("  Copa  ");
        f.setVideojuego("v".repeat(80));
        f.setTipo("t".repeat(50));
        f.setPais(" Chile ");
        f.setCiudad("Santiago");

        // Assert
        assertThat(f.getNombre()).isEqualTo("Copa");
        assertThat(f.getVideojuego()).hasSize(60);
        assertThat(f.getTipo()).hasSize(40);
        assertThat(f.getPais()).isEqualTo("Chile");
        assertThat(f.getCiudad()).isEqualTo("Santiago");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void textosVaciosQuedanNulos(String valor) {
        // Arrange
        BusquedaForm f = new BusquedaForm();

        // Act
        f.setNombre(valor);

        // Assert
        assertThat(f.getNombre()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ONLINE", "PRESENCIAL"})
    void modalidadesConocidasSeAceptan(String modalidad) {
        // Arrange
        BusquedaForm f = new BusquedaForm();

        // Act
        f.setModalidad(modalidad);

        // Assert
        assertThat(f.getModalidad()).isEqualTo(modalidad);
    }

    @Test
    void modalidadDesconocidaSeIgnora() {
        // Arrange
        BusquedaForm f = new BusquedaForm();

        // Act
        f.setModalidad("HIBRIDO");

        // Assert
        assertThat(f.getModalidad()).isNull();
    }

    @Test
    void lasFechasSeGuardanSinCambios() {
        // Arrange
        BusquedaForm f = new BusquedaForm();
        LocalDate desde = LocalDate.of(2026, 11, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 31);

        // Act
        f.setDesde(desde);
        f.setHasta(hasta);

        // Assert
        assertThat(f.getDesde()).isEqualTo(desde);
        assertThat(f.getHasta()).isEqualTo(hasta);
    }
}
