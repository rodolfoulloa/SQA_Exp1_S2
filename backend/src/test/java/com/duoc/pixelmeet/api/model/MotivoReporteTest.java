package com.duoc.pixelmeet.api.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida los motivos de reporte de un comentario y sus etiquetas para mostrar. */
class MotivoReporteTest {

    @Test
    void cadaMotivoTieneUnaEtiquetaLegible() {
        // Arrange
        String nombre = "ILEGAL";

        // Act
        MotivoReporte motivo = MotivoReporte.valueOf(nombre);

        // Assert
        assertThat(motivo.getEtiqueta()).isEqualTo("Contenido ilegal (drogas, armas, piratería, estafas)");
        assertThat(MotivoReporte.values()).containsExactly(MotivoReporte.OFENSIVO, MotivoReporte.ODIO_O_ACOSO,
                MotivoReporte.ILEGAL, MotivoReporte.SPAM);
        assertThat(MotivoReporte.OFENSIVO.getEtiqueta()).isEqualTo("Lenguaje ofensivo o insultos");
        assertThat(MotivoReporte.ODIO_O_ACOSO.getEtiqueta()).isEqualTo("Odio, amenazas o acoso");
        assertThat(MotivoReporte.SPAM.getEtiqueta()).isEqualTo("Spam o publicidad");
    }
}
