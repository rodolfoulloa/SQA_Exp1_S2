package com.duoc.pixelmeet.web;

import com.duoc.pixelmeet.web.client.ApiDtos.CompartirResultado;
import com.duoc.pixelmeet.web.client.ApiDtos.Foto;
import com.duoc.pixelmeet.web.client.ApiDtos.ReporteResultado;
import com.duoc.pixelmeet.web.client.ApiException;
import com.duoc.pixelmeet.web.client.PixelMeetApiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Vistas y acciones de comunidad: fotos y videos, comentarios, valoraciones y compartir. */
@SpringBootTest
@AutoConfigureMockMvc
class ComunidadWebTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PixelMeetApiClient api;

    @BeforeEach
    void apiSimulada() {
        when(api.detalle(anyLong(), anyString())).thenReturn(Datos.detalle(1, "Copa Andina de Valorant"));
        when(api.comunidad(anyLong(), anyString())).thenReturn(Datos.comunidad(false));
        when(api.home()).thenReturn(Datos.home());
    }

    // ---------------- Vistas ----------------

    @Test
    void detalleMuestraGaleriaComentariosValoracionYCompartirEscapandoElContenido() throws Exception {
        mvc.perform(get("/eventos/1").with(authentication(Datos.gamer())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/eventos/1/media/7")))
                .andExpect(content().string(containsString("https://www.youtube.com/watch?v=dQw4w9WgXcQ")))
                .andExpect(content().string(containsString("4,5 / 5")))
                .andExpect(content().string(containsString("Compartido 3 veces")))
                .andExpect(content().string(containsString("&lt;img src=x onerror=alert(1)&gt;")))
                .andExpect(content().string(not(containsString("<img src=x onerror"))))
                // El comentario ajeno se puede reportar con un motivo de la lista.
                .andExpect(content().string(containsString("/eventos/1/comentarios/3/reportar")))
                .andExpect(content().string(containsString("Spam o publicidad")))
                // Sin permiso de edicion no aparece el formulario de subida.
                .andExpect(content().string(not(containsString("Subir foto"))));
    }

    @Test
    void elDuenoVeElFormularioDeSubidaConCsrf() throws Exception {
        when(api.comunidad(anyLong(), anyString())).thenReturn(Datos.comunidad(true));
        mvc.perform(get("/eventos/1").with(authentication(Datos.gamer())))
                .andExpect(content().string(allOf(containsString("Subir foto"),
                        containsString("enctype=\"multipart/form-data\""), containsString("name=\"_csrf\""))));
    }

    @Test
    void homeMuestraLoCompartidoEscapado() throws Exception {
        mvc.perform(get("/home"))
                .andExpect(content().string(containsString("Compartidos por la comunidad")))
                .andExpect(content().string(containsString("&lt;script&gt;alert(&#39;xss&#39;)&lt;/script&gt;")))
                .andExpect(content().string(not(containsString("<script>alert('xss')"))));
    }

    // ---------------- Acciones ----------------

    @Test
    void accionesExigenLoginYCsrf() throws Exception {
        mvc.perform(post("/eventos/1/comentarios").with(csrf()).param("texto", "hola"))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(post("/eventos/1/comentarios").with(authentication(Datos.gamer())).param("texto", "hola"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/eventos/1/media/7")).andExpect(redirectedUrl("/login"));
        verify(api, never()).comentar(anyLong(), anyString(), anyString());
    }

    @Test
    void subirFotoReenviaElArchivoConElJwt() throws Exception {
        byte[] datos = {(byte) 0x89, 'P', 'N', 'G'};
        mvc.perform(multipart("/eventos/1/fotos").file(new MockMultipartFile("archivo", "f.png", "image/png", datos))
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#galeria"))
                .andExpect(flash().attribute("mensaje", "Foto agregada al evento"));
        verify(api).subirFoto(eq(1L), eq(datos), eq("f.png"), eq(Datos.TOKEN_GAMER));
    }

    @Test
    void errorDeValidacionDeLaApiSeMuestraEnLaPagina() throws Exception {
        when(api.subirFoto(anyLong(), any(), any(), anyString())).thenThrow(new ApiException(
                ApiException.Tipo.VALIDACION, "Datos inválidos", Map.of("archivo", "Solo se permiten imágenes JPG o PNG")));
        mvc.perform(multipart("/eventos/1/fotos").file(new MockMultipartFile("archivo", "x.png", "image/png", new byte[]{1}))
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(flash().attribute("error", "Solo se permiten imágenes JPG o PNG"));
    }

    @Test
    void sinPermisoSeAvisaSinRomperLaPagina() throws Exception {
        when(api.agregarVideo(anyLong(), anyString(), anyString())).thenThrow(new ApiException(
                ApiException.Tipo.PROHIBIDO, "Prohibido", Map.of()));
        mvc.perform(post("/eventos/1/videos").param("url", "https://youtu.be/dQw4w9WgXcQ")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(flash().attribute("error", "No tienes permisos para esta acción"));
    }

    @Test
    void fotoSeEntregaSoloSiEsUnaImagenConocida() throws Exception {
        when(api.foto(1L, 7L, Datos.TOKEN_GAMER)).thenReturn(new Foto(new byte[]{1, 2}, "image/png"));
        mvc.perform(get("/eventos/1/media/7").with(authentication(Datos.gamer())))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
        when(api.foto(1L, 8L, Datos.TOKEN_GAMER)).thenReturn(new Foto(new byte[]{1}, "text/html"));
        mvc.perform(get("/eventos/1/media/8").with(authentication(Datos.gamer())))
                .andExpect(status().isNotFound());
    }

    @Test
    void comentarValorarYEliminar() throws Exception {
        mvc.perform(post("/eventos/1/comentarios").param("texto", "¡Nos vemos!")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#comentarios"));
        verify(api).comentar(1L, "¡Nos vemos!", Datos.TOKEN_GAMER);

        mvc.perform(post("/eventos/1/valoracion").param("estrellas", "5")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#valoracion"));
        verify(api).valorar(1L, 5, Datos.TOKEN_GAMER);

        mvc.perform(post("/eventos/1/comentarios/3/eliminar").with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#comentarios"));
        verify(api).eliminarComentario(1L, 3L, Datos.TOKEN_GAMER);
    }

    @Test
    void compartirEnElSitioYEnRedesSinRedireccionAbierta() throws Exception {
        when(api.compartir(anyLong(), anyString(), any(), anyString())).thenReturn(new CompartirResultado(4));
        mvc.perform(post("/eventos/1/compartir").param("canal", "SITIO").param("mensaje", "¡Vamos!")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#compartir"));
        verify(api).compartir(1L, "SITIO", "¡Vamos!", Datos.TOKEN_GAMER);

        mvc.perform(post("/eventos/1/compartir").param("canal", "WHATSAPP").param("mensaje", "ignorado")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("https://wa.me/?text=Mira%20este%20evento%20en%20PixelMeet:%20Copa%20Andina%20de%20Valorant%20http://localhost/eventos/1"));
        verify(api).compartir(eq(1L), eq("WHATSAPP"), isNull(), eq(Datos.TOKEN_GAMER));

        mvc.perform(post("/eventos/1/compartir").param("canal", "https://evil.example")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#compartir"))
                .andExpect(flash().attribute("error", "Canal para compartir no permitido"));
    }

    @Test
    void enlacesDeRedesUsanSoloDominiosPermitidos() throws Exception {
        when(api.compartir(anyLong(), anyString(), any(), anyString())).thenReturn(new CompartirResultado(1));
        for (String[] caso : new String[][]{{"X", "https://twitter.com/intent/tweet?"},
                {"FACEBOOK", "https://www.facebook.com/sharer/sharer.php?u="},
                {"LINKEDIN", "https://www.linkedin.com/sharing/share-offsite/?url="}}) {
            mvc.perform(post("/eventos/1/compartir").param("canal", caso[0])
                            .with(authentication(Datos.gamer())).with(csrf()))
                    .andExpect(header().string("Location", startsWith(caso[1])));
        }
    }

    @Test
    void eliminarMediaYManejoDeErrores() throws Exception {
        mvc.perform(post("/eventos/1/media/7/eliminar").with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#galeria"))
                .andExpect(flash().attribute("mensaje", "Contenido eliminado"));
        verify(api).eliminarMedia(1L, 7L, Datos.TOKEN_GAMER);

        // Sin archivo no se llama a la API.
        mvc.perform(multipart("/eventos/1/fotos").with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(flash().attribute("error", "Selecciona una imagen JPG o PNG"));
        verify(api, never()).subirFoto(anyLong(), any(), any(), anyString());

        // Error de validacion sin campos: se muestra el mensaje general.
        when(api.valorar(anyLong(), any(), anyString())).thenThrow(new ApiException(
                ApiException.Tipo.VALIDACION, "Solicitud inválida", Map.of()));
        mvc.perform(post("/eventos/1/valoracion").with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(flash().attribute("error", "Solicitud inválida"));

        // Comentario rechazado: se conserva el texto escrito para no perderlo.
        when(api.comentar(anyLong(), anyString(), anyString())).thenThrow(new ApiException(
                ApiException.Tipo.VALIDACION, "Datos inválidos", Map.of("texto", "Demasiado largo")));
        mvc.perform(post("/eventos/1/comentarios").param("texto", "hola").with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(flash().attribute("textoComentario", "hola"))
                .andExpect(flash().attribute("error", "Demasiado largo"));

        // Otros errores de la API (servicio caido) van a la pagina de error global.
        org.mockito.Mockito.doThrow(new ApiException(ApiException.Tipo.NO_DISPONIBLE, "caida", new RuntimeException()))
                .when(api).eliminarComentario(anyLong(), anyLong(), anyString());
        mvc.perform(post("/eventos/1/comentarios/3/eliminar").with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(status().isServiceUnavailable());
        when(api.compartir(anyLong(), anyString(), any(), anyString())).thenThrow(new ApiException(
                ApiException.Tipo.PROHIBIDO, "no", Map.of()));
        mvc.perform(post("/eventos/1/compartir").param("canal", "SITIO").with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(flash().attribute("error", "No tienes permisos para esta acción"));
    }

    @Test
    void fotoComparaPorContenido() {
        org.assertj.core.api.Assertions.assertThat(new Foto(new byte[]{1, 2}, "image/png"))
                .isEqualTo(new Foto(new byte[]{1, 2}, "image/png"))
                .hasSameHashCodeAs(new Foto(new byte[]{1, 2}, "image/png"))
                .hasToString("Foto[2 bytes, image/png]");
    }

    // ---------------- Moderacion de comentarios ----------------

    @Test
    void comentarioRetenidoYReporteMuestranSusAvisos() throws Exception {
        // Arrange
        when(api.comentar(anyLong(), anyString(), anyString()))
                .thenReturn(Datos.comentario(6L, "camirojas", "texto dudoso", "EN_REVISION", true, false));
        when(api.reportarComentario(anyLong(), anyLong(), anyString(), anyString()))
                .thenReturn(new ReporteResultado(2, true));

        // Act + Assert
        mvc.perform(post("/eventos/1/comentarios").param("texto", "texto dudoso")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("mensaje", containsString("quedó en revisión")));
        mvc.perform(post("/eventos/1/comentarios/3/reportar").param("motivo", "ODIO_O_ACOSO")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("mensaje", containsString("quedó oculto")));
        verify(api).reportarComentario(1L, 3L, "ODIO_O_ACOSO", Datos.TOKEN_GAMER);
    }

    @Test
    void reporteInvalidoOSinCsrfNoLlegaALaApi() throws Exception {
        // Act
        mvc.perform(post("/eventos/1/comentarios/3/reportar").param("motivo", "INVENTADO")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(flash().attribute("error", "Selecciona un motivo válido para el reporte"));
        mvc.perform(post("/eventos/1/comentarios/3/reportar").param("motivo", "SPAM")
                        .with(authentication(Datos.gamer())))
                .andExpect(status().isForbidden());

        // Assert
        verify(api, never()).reportarComentario(anyLong(), anyLong(), anyString(), anyString());
    }

    @Test
    void reporteDuplicadoMuestraElMensajeDeLaApi() throws Exception {
        // Arrange
        when(api.reportarComentario(anyLong(), anyLong(), anyString(), anyString())).thenThrow(new ApiException(
                ApiException.Tipo.VALIDACION, "Ya reportaste este comentario", Map.of()));

        // Act + Assert
        mvc.perform(post("/eventos/1/comentarios/3/reportar").param("motivo", "SPAM")
                        .with(authentication(Datos.gamer())).with(csrf()))
                .andExpect(flash().attribute("error", "Ya reportaste este comentario"));
    }

    @Test
    void comentarioPropioEnRevisionSeMarcaYNoSePuedeReportar() throws Exception {
        // Arrange
        when(api.comunidad(anyLong(), anyString())).thenReturn(Datos.comunidad(false, java.util.List.of(
                Datos.comentario(6L, "camirojas", "texto dudoso", "EN_REVISION", true, false))));

        // Act + Assert
        mvc.perform(get("/eventos/1").with(authentication(Datos.gamer())))
                .andExpect(content().string(containsString("En revisión")))
                .andExpect(content().string(not(containsString("/eventos/1/comentarios/6/reportar"))));
    }
}
