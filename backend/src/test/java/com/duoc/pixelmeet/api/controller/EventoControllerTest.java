package com.duoc.pixelmeet.api.controller;

import com.duoc.pixelmeet.api.dto.BusquedaEventos;
import com.duoc.pixelmeet.api.dto.EventoDetalleDto;
import com.duoc.pixelmeet.api.dto.EventoRequest;
import com.duoc.pixelmeet.api.dto.EventoResumenDto;
import com.duoc.pixelmeet.api.dto.FiltrosDto;
import com.duoc.pixelmeet.api.model.Modalidad;
import com.duoc.pixelmeet.api.service.EventoService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Valida que el controlador de eventos arme los criterios de busqueda y delegue en EventoService. */
@ExtendWith(MockitoExtension.class)
class EventoControllerTest {

    @Mock
    private EventoService eventoService;

    @InjectMocks
    private EventoController controller;

    @Test
    void buscarArmaLosCriteriosConLosParametros() {
        // Arrange
        LocalDate desde = LocalDate.of(2026, 12, 1);
        LocalDate hasta = LocalDate.of(2026, 12, 31);
        when(eventoService.buscar(any())).thenReturn(List.of());

        // Act
        List<EventoResumenDto> res = controller.buscar("copa", "Valorant", "Torneo", "Chile", "Santiago", desde,
                hasta, Modalidad.PRESENCIAL);

        // Assert
        ArgumentCaptor<BusquedaEventos> criterios = ArgumentCaptor.forClass(BusquedaEventos.class);
        verify(eventoService).buscar(criterios.capture());
        assertThat(res).isEmpty();
        assertThat(criterios.getValue()).isEqualTo(new BusquedaEventos("copa", "Valorant", "Torneo", "Chile",
                "Santiago", desde, hasta, Modalidad.PRESENCIAL));
    }

    @Test
    void filtrosYDetalleDelegaEnElServicio() {
        // Arrange
        FiltrosDto filtros = new FiltrosDto(List.of(), List.of(), List.of(), List.of(), List.of("ONLINE"));
        EventoDetalleDto detalle = mock(EventoDetalleDto.class);
        when(eventoService.filtros()).thenReturn(filtros);
        when(eventoService.detalle(3L)).thenReturn(detalle);

        // Act
        FiltrosDto r1 = controller.filtros();
        EventoDetalleDto r2 = controller.detalle(3L);

        // Assert
        assertThat(r1).isSameAs(filtros);
        assertThat(r2).isSameAs(detalle);
    }

    @Test
    void publicarUsaElUsuarioDelToken() {
        // Arrange
        EventoRequest req = new EventoRequest("Copa", "Valorant", "Torneo", Modalidad.ONLINE, "Chile", "Santiago",
                LocalDateTime.of(2026, 12, 20, 18, 0), "Resumen largo", "Descripcion larga", null,
                "https://twitch.tv/copa", "Ninguno", "Formulario", "Gratis", null);
        EventoDetalleDto detalle = mock(EventoDetalleDto.class);
        when(eventoService.publicar("gamer1", req)).thenReturn(detalle);

        // Act
        EventoDetalleDto res = controller.publicar(new TestingAuthenticationToken("gamer1", null), req);

        // Assert
        assertThat(res).isSameAs(detalle);
    }
}
