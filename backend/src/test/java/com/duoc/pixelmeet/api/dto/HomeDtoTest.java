package com.duoc.pixelmeet.api.dto;

import com.duoc.pixelmeet.api.dto.ComunidadDtos.CompartidoDto;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que la pagina de inicio agregue los compartidos sin perder el resto de los datos. */
class HomeDtoTest {

    @Test
    void conCompartidosDevuelveUnaCopiaConLaNuevaLista() {
        // Arrange
        BannerDto banner = new BannerDto(1L, "NeoKeys", "Descuento", "Ver", "b.svg");
        HomeDto home = new HomeDto(List.of(), List.of(), List.of(banner), List.of());
        CompartidoDto compartido = new CompartidoDto(1L, "Copa", "camirojas", "avatar-2", "Vamos",
                LocalDateTime.of(2026, 11, 1, 12, 0));

        // Act
        HomeDto resultado = home.conCompartidos(List.of(compartido));

        // Assert
        assertThat(resultado.compartidos()).containsExactly(compartido);
        assertThat(resultado.banners()).containsExactly(banner);
        assertThat(resultado.recientes()).isEmpty();
        assertThat(resultado.populares()).isEmpty();
        assertThat(home.compartidos()).isEmpty();
    }
}
