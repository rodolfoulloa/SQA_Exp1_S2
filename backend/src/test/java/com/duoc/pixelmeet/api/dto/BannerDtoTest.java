package com.duoc.pixelmeet.api.dto;

import com.duoc.pixelmeet.api.model.Banner;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida la conversion de un Banner a su DTO publico. */
class BannerDtoTest {

    @Test
    void desdeCopiaLosDatosDelBanner() {
        // Arrange
        Banner banner = new Banner("NeoKeys", "Descuento gamer", "Ver teclados", "banner.svg", 1);

        // Act
        BannerDto dto = BannerDto.desde(banner);

        // Assert
        assertThat(dto.id()).isNull();
        assertThat(dto.marca()).isEqualTo("NeoKeys");
        assertThat(dto.mensaje()).isEqualTo("Descuento gamer");
        assertThat(dto.llamado()).isEqualTo("Ver teclados");
        assertThat(dto.imagen()).isEqualTo("banner.svg");
    }
}
