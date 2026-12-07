package com.duoc.pixelmeet.web.controller;

import com.duoc.pixelmeet.web.Datos;
import com.duoc.pixelmeet.web.client.ApiException;
import com.duoc.pixelmeet.web.client.PixelMeetApiClient;
import com.duoc.pixelmeet.web.form.Catalogos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** Valida la busqueda publica, la publicacion y el detalle de eventos, con la API simulada. */
@SpringBootTest
@AutoConfigureMockMvc
class EventoControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PixelMeetApiClient api;

    @BeforeEach
    void apiSimulada() {
        when(api.filtros()).thenReturn(Datos.filtros());
        when(api.buscar(any())).thenReturn(List.of(Datos.resumen(1, "Copa Andina de Valorant")));
    }

    private static MockHttpServletRequestBuilder publicarValido() {
        return post("/eventos/nuevo").with(authentication(Datos.gamer())).with(csrf())
                .param("nombre", "Torneo Online").param("videojuego", "Valorant").param("tipo", "Torneo")
                .param("modalidad", "ONLINE").param("pais", "Chile").param("ciudad", "Santiago")
                .param("fechaHora", "2027-01-15T18:30").param("resumen", "Torneo online abierto")
                .param("descripcion", "Fase de grupos y playoffs").param("enlaceAcceso", "https://twitch.tv/x")
                .param("requisitos", "Cuenta Riot").param("inscripcion", "Formulario web").param("precio", "Gratis");
    }

    @Test
    void busquedaPublicaMuestraEventosYFiltros() throws Exception {
        // Act + Assert
        mvc.perform(get("/eventos").param("videojuego", "Valorant"))
                .andExpect(status().isOk())
                .andExpect(view().name("eventos"))
                .andExpect(model().attribute("eventos", hasSize(1)))
                .andExpect(model().attributeExists("opciones"))
                .andExpect(model().attributeDoesNotExist("errorBusqueda"));
    }

    @Test
    void busquedaInvalidaMuestraElMensajeSinResultados() throws Exception {
        // Arrange
        when(api.buscar(any())).thenThrow(new ApiException(ApiException.Tipo.VALIDACION,
                "Rango de fechas inválido", Map.of()));

        // Act + Assert
        mvc.perform(get("/eventos").param("desde", "2027-01-10").param("hasta", "2027-01-01"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("eventos", hasSize(0)))
                .andExpect(model().attribute("errorBusqueda", "Rango de fechas inválido"));
    }

    @Test
    void busquedaConApiCaidaMuestraLaPaginaDeError() throws Exception {
        // Arrange
        when(api.buscar(any())).thenThrow(new ApiException(ApiException.Tipo.NO_DISPONIBLE, "Caida", Map.of()));

        // Act + Assert
        mvc.perform(get("/eventos"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(view().name("error"));
    }

    @Test
    void formularioDePublicacionSeMuestraVacio() throws Exception {
        // Act + Assert
        mvc.perform(get("/eventos/nuevo").with(authentication(Datos.gamer())))
                .andExpect(status().isOk())
                .andExpect(view().name("evento-nuevo"))
                .andExpect(model().attributeExists("eventoForm"));
    }

    @Test
    void publicarValidoRedirigeAlDetalleConMensaje() throws Exception {
        // Arrange
        when(api.publicarEvento(any(), anyString())).thenReturn(Datos.detalle(77, "Torneo Online"));

        // Act + Assert
        mvc.perform(publicarValido())
                .andExpect(redirectedUrl("/eventos/77"))
                .andExpect(flash().attribute("mensaje", "Evento publicado correctamente"));
    }

    @Test
    void publicarSinDatosNoLlamaALaApi() throws Exception {
        // Act
        mvc.perform(post("/eventos/nuevo").with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("evento-nuevo"))
                .andExpect(model().attributeHasFieldErrors("eventoForm", "nombre", "fechaHora"));

        // Assert
        verify(api, never()).publicarEvento(any(), anyString());
    }

    @Test
    void errorDeCampoDeLaApiSeMuestraEnElFormulario() throws Exception {
        // Arrange
        when(api.publicarEvento(any(), anyString())).thenThrow(new ApiException(ApiException.Tipo.VALIDACION,
                "Datos inválidos", Map.of("nombre", "Ya existe un evento con ese nombre")));

        // Act + Assert
        mvc.perform(publicarValido())
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("eventoForm", "nombre"));
    }

    @Test
    void detalleCargaEventoYComunidadConElJwt() throws Exception {
        // Arrange
        when(api.detalle(anyLong(), anyString())).thenReturn(Datos.detalle(1, "Copa Andina de Valorant"));
        when(api.comunidad(anyLong(), anyString())).thenReturn(Datos.comunidad(false));

        // Act
        mvc.perform(get("/eventos/1").with(authentication(Datos.gamer())))
                .andExpect(status().isOk())
                .andExpect(view().name("evento-detalle"))
                .andExpect(model().attributeExists("evento", "comunidad", "redes", "motivosReporte"));

        // Assert
        verify(api).detalle(1L, Datos.TOKEN_GAMER);
        verify(api).comunidad(1L, Datos.TOKEN_GAMER);
    }

    @Test
    void detalleOfreceLosMotivosDeReporteSoloEnComentariosReportables() throws Exception {
        // Arrange
        when(api.detalle(anyLong(), anyString())).thenReturn(Datos.detalle(1, "Copa Andina de Valorant"));
        when(api.comunidad(anyLong(), anyString())).thenReturn(Datos.comunidad(false, List.of(
                Datos.comentario(3L, "diegomz", "Comentario ajeno", "PUBLICADO", false, true),
                Datos.comentario(4L, "camirojas", "Comentario propio", "PUBLICADO", true, false))));

        // Act + Assert
        mvc.perform(get("/eventos/1").with(authentication(Datos.gamer())))
                .andExpect(status().isOk())
                .andExpect(model().attribute("motivosReporte", Catalogos.MOTIVOS_REPORTE))
                .andExpect(content().string(allOf(containsString("/eventos/1/comentarios/3/reportar"),
                        containsString("Enviar reporte"), containsString("value=\"OFENSIVO\""),
                        containsString("Lenguaje ofensivo o insultos"), containsString("value=\"SPAM\""),
                        containsString("/eventos/1/comentarios/4/eliminar"))))
                .andExpect(content().string(not(containsString("/eventos/1/comentarios/4/reportar"))))
                .andExpect(content().string(not(containsString("/eventos/1/comentarios/3/eliminar"))))
                .andExpect(content().string(not(containsString("badge text-bg-warning\">En revisión"))));
    }

    @Test
    void comentarioPropioEnRevisionMuestraLaInsigniaYSeEscapa() throws Exception {
        // Arrange
        when(api.detalle(anyLong(), anyString())).thenReturn(Datos.detalle(1, "Copa Andina de Valorant"));
        when(api.comunidad(anyLong(), anyString())).thenReturn(Datos.comunidad(false, List.of(
                Datos.comentario(5L, "camirojas", "<script>alert(1)</script> idiota", "EN_REVISION", true, false))));

        // Act + Assert
        mvc.perform(get("/eventos/1").with(authentication(Datos.gamer())))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(containsString("badge text-bg-warning\">En revisión"),
                        containsString("Solo tú lo ves hasta que un administrador lo revise."),
                        containsString("&lt;script&gt;alert(1)&lt;/script&gt; idiota"))))
                .andExpect(content().string(not(containsString("<script>alert(1)</script>"))))
                .andExpect(content().string(not(containsString("/eventos/1/comentarios/5/reportar"))));
    }
}
