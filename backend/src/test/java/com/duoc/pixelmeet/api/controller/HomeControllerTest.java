package com.duoc.pixelmeet.api.controller;

import com.duoc.pixelmeet.api.dto.ComunidadDtos.CompartidoDto;
import com.duoc.pixelmeet.api.dto.HomeDto;
import com.duoc.pixelmeet.api.service.ComunidadService;
import com.duoc.pixelmeet.api.service.EventoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** Valida que el home combine los 6 eventos de cada lista con lo compartido por la comunidad. */
@ExtendWith(MockitoExtension.class)
class HomeControllerTest {

    @Mock
    private EventoService eventoService;
    @Mock
    private ComunidadService comunidadService;

    @InjectMocks
    private HomeController controller;

    @Test
    void homeAgregaLosCompartidosRecientes() {
        // Arrange
        CompartidoDto compartido = new CompartidoDto(1L, "Copa", "camirojas", "avatar-2", "Vamos",
                LocalDateTime.of(2026, 11, 1, 12, 0));
        when(eventoService.home(6)).thenReturn(new HomeDto(List.of(), List.of(), List.of(), List.of()));
        when(comunidadService.compartidosRecientes()).thenReturn(List.of(compartido));

        // Act
        HomeDto home = controller.home();

        // Assert
        assertThat(home.compartidos()).containsExactly(compartido);
    }
}
