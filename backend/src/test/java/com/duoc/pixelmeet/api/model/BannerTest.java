package com.duoc.pixelmeet.api.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida la creacion de un banner comercial y su activacion. */
class BannerTest {

    @Test
    void nuevoBannerQuedaActivoYPuedeDesactivarse() {
        // Arrange
        Banner banner = new Banner("ByteNet", "Plan gamer 1 Gbps", "Cotizar plan", "banner-bytenet.svg", 2);

        // Act
        boolean activoAlCrear = banner.isActivo();
        banner.setActivo(false);

        // Assert
        assertThat(activoAlCrear).isTrue();
        assertThat(banner.isActivo()).isFalse();
        assertThat(banner.getId()).isNull();
        assertThat(banner.getMarca()).isEqualTo("ByteNet");
        assertThat(banner.getMensaje()).isEqualTo("Plan gamer 1 Gbps");
        assertThat(banner.getLlamado()).isEqualTo("Cotizar plan");
        assertThat(banner.getImagen()).isEqualTo("banner-bytenet.svg");
        assertThat(banner.getOrden()).isEqualTo(2);
    }

    @Test
    void elConstructorProtegidoParaJpaCreaUnBannerVacio() {
        // Arrange / Act
        Banner banner = new Banner();

        // Assert
        assertThat(banner.getMarca()).isNull();
        assertThat(banner.isActivo()).isTrue();
    }
}
