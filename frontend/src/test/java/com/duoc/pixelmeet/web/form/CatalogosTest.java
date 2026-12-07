package com.duoc.pixelmeet.web.form;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Valida las listas fijas de juegos, avatares y motivos de reporte que ofrecen los formularios. */
class CatalogosTest {

    @Test
    void juegosYAvataresSonListasFijasSinRepetidos() {
        // Arrange + Act
        var juegos = Catalogos.JUEGOS;
        var avatares = Catalogos.AVATARES;

        // Assert
        assertThat(juegos).hasSize(12).doesNotHaveDuplicates().contains("Valorant");
        assertThat(avatares).containsExactly("avatar-1", "avatar-2", "avatar-3", "avatar-4");
        assertThatThrownBy(() -> juegos.add("Otro")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void motivosDeReporteSonLosQueAceptaLaApiEnOrden() {
        // Arrange + Act
        var motivos = Catalogos.MOTIVOS_REPORTE;

        // Assert
        assertThat(motivos.keySet()).containsExactly("OFENSIVO", "ODIO_O_ACOSO", "ILEGAL", "SPAM");
        assertThat(motivos).containsEntry("ILEGAL", "Contenido ilegal");
        assertThat(motivos.values()).allSatisfy(texto -> assertThat(texto).isNotBlank());
    }
}
