package com.duoc.pixelmeet.api.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida los canales en que se puede compartir un evento. */
class CanalCompartirTest {

    @Test
    void incluyeElSitioYLasRedesSociales() {
        // Arrange
        String nombre = "WHATSAPP";

        // Act
        CanalCompartir canal = CanalCompartir.valueOf(nombre);

        // Assert
        assertThat(canal).isEqualTo(CanalCompartir.WHATSAPP);
        assertThat(CanalCompartir.values()).containsExactly(CanalCompartir.SITIO, CanalCompartir.X,
                CanalCompartir.FACEBOOK, CanalCompartir.WHATSAPP, CanalCompartir.LINKEDIN);
    }
}
