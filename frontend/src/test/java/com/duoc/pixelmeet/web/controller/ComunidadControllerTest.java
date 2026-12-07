package com.duoc.pixelmeet.web.controller;

import com.duoc.pixelmeet.web.Datos;
import com.duoc.pixelmeet.web.client.ApiDtos.CompartirResultado;
import com.duoc.pixelmeet.web.client.ApiDtos.Foto;
import com.duoc.pixelmeet.web.client.ApiDtos.ReporteResultado;
import com.duoc.pixelmeet.web.client.ApiException;
import com.duoc.pixelmeet.web.client.PixelMeetApiClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.io.IOException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** [Privadas] Valida las acciones de comunidad sobre un evento y el manejo de errores de la API. */
@SpringBootTest
@AutoConfigureMockMvc
class ComunidadControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PixelMeetApiClient api;

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    private static ApiException validacion(Map<String, String> campos) {
        return new ApiException(ApiException.Tipo.VALIDACION, "Datos inválidos", campos);
    }

    @Test
    void archivoVacioNoSeEnviaALaApi() throws Exception {
        // Arrange
        MockMultipartFile vacio = new MockMultipartFile("archivo", "vacia.png", "image/png", new byte[0]);

        // Act
        mvc.perform(multipart("/eventos/1/fotos").file(vacio).with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#galeria"))
                .andExpect(flash().attribute("error", "Selecciona una imagen JPG o PNG"));

        // Assert
        verify(api, never()).subirFoto(anyLong(), any(), any(), anyString());
    }

    @Test
    void archivoIlegibleMuestraUnError() throws Exception {
        // Arrange
        ComunidadController controller = new ComunidadController(api, "");
        MultipartFile archivo = mock(MultipartFile.class);
        when(archivo.isEmpty()).thenReturn(false);
        when(archivo.getBytes()).thenThrow(new IOException("disco"));
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

        // Act
        String vista = controller.subirFoto(1L, archivo, redirect);

        // Assert
        assertThat(vista).isEqualTo("redirect:/eventos/1#galeria");
        assertThat(redirect.getFlashAttributes().get("error")).isEqualTo("No se pudo leer la imagen");
        verify(api, never()).subirFoto(anyLong(), any(), any(), anyString());
    }

    @Test
    void agregarVideoCorrectoMuestraMensaje() throws Exception {
        // Act
        mvc.perform(post("/eventos/1/videos").param("url", "https://youtu.be/abc")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#galeria"))
                .andExpect(flash().attribute("mensaje", "Video agregado al evento"));

        // Assert
        verify(api).agregarVideo(1L, "https://youtu.be/abc", Datos.TOKEN_GAMER);
    }

    @Test
    void eliminarMediaSinPermisoMuestraAviso() throws Exception {
        // Arrange
        doThrow(new ApiException(ApiException.Tipo.PROHIBIDO, "Prohibido", Map.of()))
                .when(api).eliminarMedia(1L, 7L, Datos.TOKEN_GAMER);

        // Act + Assert
        mvc.perform(post("/eventos/1/media/7/eliminar").with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#galeria"))
                .andExpect(flash().attribute("error", "No tienes permisos para esta acción"));
    }

    @Test
    void fotoSinTipoNoSeEntrega() throws Exception {
        // Arrange
        when(api.foto(1L, 7L, Datos.TOKEN_GAMER)).thenReturn(new Foto(new byte[]{1}, null));

        // Act + Assert
        mvc.perform(get("/eventos/1/media/7").with(authentication(Datos.gamer())))
                .andExpect(status().isNotFound());
    }

    @Test
    void comentarioInvalidoConservaElTextoYMuestraElMensaje() throws Exception {
        // Arrange
        when(api.comentar(anyLong(), anyString(), anyString())).thenThrow(validacion(Map.of()));

        // Act + Assert
        mvc.perform(post("/eventos/1/comentarios").param("texto", "")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("error", "Datos inválidos"))
                .andExpect(flash().attribute("textoComentario", ""));
    }

    @Test
    void eliminarComentarioAjenoMuestraAviso() throws Exception {
        // Arrange
        doThrow(new ApiException(ApiException.Tipo.PROHIBIDO, "Prohibido", Map.of()))
                .when(api).eliminarComentario(1L, 3L, Datos.TOKEN_GAMER);

        // Act + Assert
        mvc.perform(post("/eventos/1/comentarios/3/eliminar").with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("error", "No tienes permisos para esta acción"));
    }

    @Test
    void valoracionFueraDeRangoMuestraLosErroresDeCampos() throws Exception {
        // Arrange
        when(api.valorar(anyLong(), any(), anyString()))
                .thenThrow(validacion(Map.of("estrellas", "Debe estar entre 1 y 5")));

        // Act + Assert
        mvc.perform(post("/eventos/1/valoracion").param("estrellas", "9")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#valoracion"))
                .andExpect(flash().attribute("error", "Debe estar entre 1 y 5"));
    }

    @Test
    void compartirConApiCaidaMuestraLaPaginaDeError() throws Exception {
        // Arrange
        when(api.compartir(anyLong(), anyString(), any(), anyString()))
                .thenThrow(new ApiException(ApiException.Tipo.NO_DISPONIBLE, "Caida", Map.of()));

        // Act + Assert
        mvc.perform(post("/eventos/1/compartir").param("canal", "SITIO")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(status().isServiceUnavailable())
                .andExpect(view().name("error"));
    }

    @Test
    void compartirEnRedUsaLaUrlPublicaConfigurada() {
        // Arrange
        ComunidadController controller = new ComunidadController(api, " http://203.0.113.5/eventos/ ");
        SecurityContextHolder.getContext().setAuthentication(Datos.gamer());
        when(api.compartir(eq(1L), eq("LINKEDIN"), any(), anyString())).thenReturn(new CompartirResultado(2));
        when(api.detalle(1L, Datos.TOKEN_GAMER)).thenReturn(Datos.detalle(1, "Copa Andina"));

        // Act
        String vista = controller.compartir(1L, "LINKEDIN", "ignorado", new RedirectAttributesModelMap());

        // Assert
        assertThat(vista).isEqualTo("redirect:https://www.linkedin.com/sharing/share-offsite/"
                + "?url=http://203.0.113.5/eventos/eventos/1");
        verify(api).compartir(1L, "LINKEDIN", null, Datos.TOKEN_GAMER);
    }

    @Test
    void compartirEnRedSinUrlPublicaUsaLaDireccionDeLaPeticion() {
        // Arrange
        ComunidadController controller = new ComunidadController(api, null);
        SecurityContextHolder.getContext().setAuthentication(Datos.gamer());
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServerName("pixelmeet.local");
        request.setContextPath("/eventos");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        when(api.detalle(1L, Datos.TOKEN_GAMER)).thenReturn(Datos.detalle(1, "Copa Andina"));

        // Act
        String vista = controller.compartir(1L, "FACEBOOK", null, new RedirectAttributesModelMap());

        // Assert
        assertThat(vista).isEqualTo("redirect:https://www.facebook.com/sharer/sharer.php"
                + "?u=http://pixelmeet.local/eventos/eventos/1");
    }

    // ---------------- Moderacion de comentarios ----------------

    @Test
    void comentarioRetenidoPorElFiltroAvisaQueQuedoEnRevision() throws Exception {
        // Arrange
        when(api.comentar(1L, "eres un idiota", Datos.TOKEN_GAMER))
                .thenReturn(Datos.comentario(5L, "camirojas", "eres un idiota", "EN_REVISION", true, false));

        // Act + Assert
        mvc.perform(post("/eventos/1/comentarios").param("texto", "eres un idiota")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("mensaje", startsWith("Tu comentario quedó en revisión")))
                .andExpect(flash().attribute("mensaje", containsString("Un administrador lo revisará")));
    }

    @Test
    void comentarioPublicadoMuestraElMensajeHabitual() throws Exception {
        // Arrange
        when(api.comentar(1L, "¡Nos vemos!", Datos.TOKEN_GAMER))
                .thenReturn(Datos.comentario(5L, "camirojas", "¡Nos vemos!", "PUBLICADO", true, false));

        // Act + Assert
        mvc.perform(post("/eventos/1/comentarios").param("texto", "¡Nos vemos!")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(flash().attribute("mensaje", "Comentario publicado"));
    }

    @Test
    void reportarConMotivoValidoAgradeceYEnviaElMotivoALaApi() throws Exception {
        // Arrange
        when(api.reportarComentario(1L, 3L, "OFENSIVO", Datos.TOKEN_GAMER)).thenReturn(new ReporteResultado(1, false));

        // Act
        mvc.perform(post("/eventos/1/comentarios/3/reportar").param("motivo", "OFENSIVO")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("mensaje",
                        "Gracias por tu reporte. Un administrador lo revisará si recibe más reportes."));

        // Assert
        verify(api).reportarComentario(1L, 3L, "OFENSIVO", Datos.TOKEN_GAMER);
    }

    @Test
    void reporteQueOcultaElComentarioLoInforma() throws Exception {
        // Arrange
        when(api.reportarComentario(1L, 3L, "ILEGAL", Datos.TOKEN_GAMER)).thenReturn(new ReporteResultado(3, true));

        // Act + Assert
        mvc.perform(post("/eventos/1/comentarios/3/reportar").param("motivo", "ILEGAL")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("mensaje", containsString("quedó oculto")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "OTRO", "ofensivo", "<script>"})
    void motivoDeReporteInvalidoNoLlamaALaApi(String motivo) throws Exception {
        // Act
        mvc.perform(post("/eventos/1/comentarios/3/reportar").param("motivo", motivo)
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("error", "Selecciona un motivo válido para el reporte"));

        // Assert
        verify(api, never()).reportarComentario(anyLong(), anyLong(), anyString(), anyString());
    }

    @Test
    void reporteSinMotivoNoLlamaALaApi() throws Exception {
        // Act
        mvc.perform(post("/eventos/1/comentarios/3/reportar").with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(flash().attribute("error", "Selecciona un motivo válido para el reporte"));

        // Assert
        verify(api, never()).reportarComentario(anyLong(), anyLong(), anyString(), anyString());
    }

    @Test
    void reporteRechazadoPorLaApiMuestraSuMensaje() throws Exception {
        // Arrange: 409 (ya reportado) y 400 (propio comentario) llegan como VALIDACION.
        when(api.reportarComentario(1L, 3L, "SPAM", Datos.TOKEN_GAMER))
                .thenThrow(new ApiException(ApiException.Tipo.VALIDACION, "Ya reportaste este comentario", Map.of()));
        when(api.reportarComentario(1L, 4L, "SPAM", Datos.TOKEN_GAMER)).thenThrow(validacion(
                Map.of("comentario", "No puedes reportar tu propio comentario")));

        // Act + Assert
        mvc.perform(post("/eventos/1/comentarios/3/reportar").param("motivo", "SPAM")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("error", "Ya reportaste este comentario"));
        mvc.perform(post("/eventos/1/comentarios/4/reportar").param("motivo", "SPAM")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(flash().attribute("error", "No puedes reportar tu propio comentario"));
    }

    @Test
    void reporteConApiCaidaMuestraLaPaginaDeError() throws Exception {
        // Arrange
        when(api.reportarComentario(anyLong(), anyLong(), anyString(), anyString()))
                .thenThrow(new ApiException(ApiException.Tipo.NO_ENCONTRADO, "Comentario no encontrado", Map.of()));

        // Act + Assert
        mvc.perform(post("/eventos/1/comentarios/99/reportar").param("motivo", "SPAM")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"));
    }

    @Test
    void reportarExigeSesionYTokenCsrf() throws Exception {
        // Act
        mvc.perform(post("/eventos/1/comentarios/3/reportar").param("motivo", "SPAM")
                        .with(authentication(Datos.gamer())))
                .andExpect(status().isForbidden());
        mvc.perform(post("/eventos/1/comentarios/3/reportar").param("motivo", "SPAM").with(csrf()))
                .andExpect(redirectedUrl("/login"));

        // Assert
        verify(api, never()).reportarComentario(anyLong(), anyLong(), anyString(), anyString());
    }
}
