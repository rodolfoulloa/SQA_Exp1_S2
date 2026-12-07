package com.duoc.pixelmeet.web.controller;

import com.duoc.pixelmeet.web.Datos;
import com.duoc.pixelmeet.web.client.ApiDtos.ComentarioModeracion;
import com.duoc.pixelmeet.web.client.ApiException;
import com.duoc.pixelmeet.web.client.PixelMeetApiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** [Privada, solo ADMIN] Panel de moderacion de comentarios, con la API simulada. */
@SpringBootTest
@AutoConfigureMockMvc
class ModeracionControllerTest {

    private static final ComentarioModeracion EN_REVISION =
            Datos.moderacion(11L, "<script>alert('xss')</script> eres un idiota", "EN_REVISION");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PixelMeetApiClient api;

    @BeforeEach
    void apiSimulada() {
        when(api.panelModeracion(anyString(), anyString()))
                .thenAnswer(inv -> Datos.panel(inv.getArgument(0), List.of(EN_REVISION)));
    }

    @Test
    void adminVeElPanelConPestanasYTotales() throws Exception {
        // Act
        mvc.perform(get("/admin/comentarios").with(authentication(Datos.admin())))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-comentarios"))
                .andExpect(model().attribute("estado", "EN_REVISION"))
                .andExpect(content().string(allOf(containsString("Moderación de comentarios"),
                        containsString("En revisión"), containsString("Publicados"), containsString("Rechazados"),
                        containsString("/admin/comentarios?estado=PUBLICADO"), containsString(">17<"),
                        containsString(">3<"), containsString(">5<"), containsString("2 reportes"),
                        containsString("OFENSIVO, SPAM"), containsString("Posible lenguaje ofensivo"),
                        containsString("/admin/comentarios/11/aprobar"), containsString("/admin/comentarios/11/rechazar"),
                        containsString("Aprobar y publicar"), containsString("name=\"_csrf\""))));

        // Assert
        verify(api).panelModeracion("EN_REVISION", Datos.TOKEN_ADMIN);
    }

    @Test
    void elTextoDelComentarioSeEscapaEnElPanel() throws Exception {
        // Act + Assert
        mvc.perform(get("/admin/comentarios").with(authentication(Datos.admin())))
                .andExpect(content().string(containsString("&lt;script&gt;alert(&#39;xss&#39;)&lt;/script&gt;")))
                .andExpect(content().string(not(containsString("<script>alert('xss')"))));
    }

    @Test
    void estadoInvalidoVuelveAEnRevision() throws Exception {
        // Act
        mvc.perform(get("/admin/comentarios").param("estado", "<b>TODOS</b>").with(authentication(Datos.admin())))
                .andExpect(status().isOk())
                .andExpect(model().attribute("estado", "EN_REVISION"));

        // Assert
        verify(api).panelModeracion("EN_REVISION", Datos.TOKEN_ADMIN);
        verify(api, never()).panelModeracion(eq("<b>TODOS</b>"), anyString());
    }

    @Test
    void pestanaDeRechazadosMuestraLaDecisionYPermiteVolverAPublicar() throws Exception {
        // Arrange
        ComentarioModeracion rechazado = new ComentarioModeracion(12L, 1L, "Copa", "diegomz", "gamer2", "spam",
                LocalDateTime.of(2026, 11, 20, 11, 0), "RECHAZADO", null, 0, List.of(), "admin",
                LocalDateTime.of(2026, 11, 21, 9, 30), "Publicidad");
        when(api.panelModeracion(eq("RECHAZADO"), anyString())).thenReturn(Datos.panel("RECHAZADO", List.of(rechazado)));

        // Act + Assert
        mvc.perform(get("/admin/comentarios").param("estado", "RECHAZADO").with(authentication(Datos.admin())))
                .andExpect(status().isOk())
                .andExpect(model().attribute("estado", "RECHAZADO"))
                .andExpect(content().string(allOf(containsString("Volver a publicar"),
                        containsString("Decidido por"), containsString("21/11/2026 09:30"),
                        containsString("Publicidad"))))
                .andExpect(content().string(not(containsString("/admin/comentarios/12/rechazar"))))
                .andExpect(content().string(not(containsString("text-bg-danger"))));
    }

    @Test
    void pestanaDePublicadosSinComentariosLoAvisa() throws Exception {
        // Arrange
        when(api.panelModeracion(eq("PUBLICADO"), anyString())).thenReturn(Datos.panel("PUBLICADO", List.of()));

        // Act + Assert
        mvc.perform(get("/admin/comentarios").param("estado", "PUBLICADO").with(authentication(Datos.admin())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No hay comentarios en este estado.")));
    }

    @Test
    void unUsuarioNormalNoEntraALaModeracion() throws Exception {
        // Act
        mvc.perform(get("/admin/comentarios").with(authentication(Datos.gamer())))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/comentarios/11/aprobar").with(csrf()).with(authentication(Datos.gamer())))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/comentarios/11/rechazar").with(csrf()).with(authentication(Datos.gamer())))
                .andExpect(status().isForbidden());

        // Assert
        verify(api, never()).panelModeracion(anyString(), anyString());
        verify(api, never()).aprobarComentario(anyLong(), any(), anyString());
        verify(api, never()).rechazarComentario(anyLong(), any(), anyString());
    }

    @Test
    void sinSesionSeRedirigeAlLogin() throws Exception {
        // Act + Assert
        mvc.perform(get("/admin/comentarios")).andExpect(redirectedUrl("/login"));
        verify(api, never()).panelModeracion(anyString(), anyString());
    }

    @Test
    void sinTokenCsrfNoSeDecideNada() throws Exception {
        // Act
        mvc.perform(post("/admin/comentarios/11/aprobar").with(authentication(Datos.admin())))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/comentarios/11/rechazar").param("motivo", "x").with(authentication(Datos.admin())))
                .andExpect(status().isForbidden());

        // Assert
        verify(api, never()).aprobarComentario(anyLong(), any(), anyString());
        verify(api, never()).rechazarComentario(anyLong(), any(), anyString());
    }

    @Test
    void aprobarLlamaALaApiConElTokenYVuelveALaPestana() throws Exception {
        // Act
        mvc.perform(post("/admin/comentarios/11/aprobar").param("volver", "RECHAZADO")
                        .with(csrf()).with(authentication(Datos.admin())))
                .andExpect(redirectedUrl("/admin/comentarios?estado=RECHAZADO"))
                .andExpect(flash().attribute("mensaje", "Comentario #11 aprobado y publicado"));

        // Assert
        verify(api).aprobarComentario(eq(11L), isNull(), eq(Datos.TOKEN_ADMIN));
    }

    @Test
    void rechazarEnviaElMotivoYVuelvePorDefectoAEnRevision() throws Exception {
        // Act
        mvc.perform(post("/admin/comentarios/11/rechazar").param("motivo", "Insultos")
                        .with(csrf()).with(authentication(Datos.admin())))
                .andExpect(redirectedUrl("/admin/comentarios?estado=EN_REVISION"))
                .andExpect(flash().attribute("mensaje", containsString("rechazado")));

        // Assert
        verify(api).rechazarComentario(11L, "Insultos", Datos.TOKEN_ADMIN);
    }

    @ParameterizedTest
    @CsvSource({"aprobar, PUBLICADO, PUBLICADO", "rechazar, RECHAZADO, RECHAZADO",
            "aprobar, https://evil.example, EN_REVISION", "rechazar, '', EN_REVISION"})
    void elParametroVolverSoloAceptaEstadosConocidos(String accion, String volver, String esperado) throws Exception {
        // Act + Assert
        mvc.perform(post("/admin/comentarios/11/" + accion).param("volver", volver)
                        .with(csrf()).with(authentication(Datos.admin())))
                .andExpect(redirectedUrl("/admin/comentarios?estado=" + esperado));
    }

    @Test
    void errorDeValidacionSeMuestraComoAviso() throws Exception {
        // Arrange
        when(api.aprobarComentario(eq(11L), any(), anyString())).thenThrow(new ApiException(
                ApiException.Tipo.VALIDACION, "Datos inválidos", Map.of("motivo", "Máximo 200 caracteres")));
        when(api.rechazarComentario(eq(11L), any(), anyString())).thenThrow(new ApiException(
                ApiException.Tipo.VALIDACION, "El comentario ya fue rechazado", Map.of()));

        // Act + Assert
        mvc.perform(post("/admin/comentarios/11/aprobar").with(csrf()).with(authentication(Datos.admin())))
                .andExpect(redirectedUrl("/admin/comentarios?estado=EN_REVISION"))
                .andExpect(flash().attribute("error", "Máximo 200 caracteres"))
                .andExpect(flash().attributeCount(1));
        mvc.perform(post("/admin/comentarios/11/rechazar").with(csrf()).with(authentication(Datos.admin())))
                .andExpect(flash().attribute("error", "El comentario ya fue rechazado"));
    }

    @Test
    void comentarioInexistenteSeMuestraComoAviso() throws Exception {
        // Arrange
        when(api.rechazarComentario(eq(99L), any(), anyString())).thenThrow(new ApiException(
                ApiException.Tipo.NO_ENCONTRADO, "Comentario no encontrado", Map.of()));
        when(api.aprobarComentario(eq(99L), any(), anyString())).thenThrow(new ApiException(
                ApiException.Tipo.NO_ENCONTRADO, "Comentario no encontrado", Map.of()));

        // Act + Assert
        mvc.perform(post("/admin/comentarios/99/rechazar").param("volver", "PUBLICADO")
                        .with(csrf()).with(authentication(Datos.admin())))
                .andExpect(redirectedUrl("/admin/comentarios?estado=PUBLICADO"))
                .andExpect(flash().attribute("error", "Comentario no encontrado"));
        mvc.perform(post("/admin/comentarios/99/aprobar").with(csrf()).with(authentication(Datos.admin())))
                .andExpect(flash().attribute("error", "Comentario no encontrado"));
    }

    @Test
    void otrosErroresDeLaApiVanALaPaginaDeError() throws Exception {
        // Arrange
        when(api.aprobarComentario(anyLong(), any(), anyString())).thenThrow(new ApiException(
                ApiException.Tipo.PROHIBIDO, "Prohibido", Map.of()));
        when(api.rechazarComentario(anyLong(), any(), anyString())).thenThrow(new ApiException(
                ApiException.Tipo.NO_DISPONIBLE, "Caida", Map.of()));
        when(api.panelModeracion(anyString(), anyString())).thenThrow(new ApiException(
                ApiException.Tipo.NO_DISPONIBLE, "Caida", Map.of()));

        // Act + Assert
        mvc.perform(post("/admin/comentarios/11/aprobar").with(csrf()).with(authentication(Datos.admin())))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error"));
        mvc.perform(post("/admin/comentarios/11/rechazar").with(csrf()).with(authentication(Datos.admin())))
                .andExpect(status().isServiceUnavailable())
                .andExpect(view().name("error"));
        mvc.perform(get("/admin/comentarios").with(authentication(Datos.admin())))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void elMenuDelAdminEnlazaALaModeracion() throws Exception {
        // Act + Assert
        mvc.perform(get("/admin/comentarios").with(authentication(Datos.admin())))
                .andExpect(content().string(allOf(containsString("href=\"/admin/comentarios\""),
                        containsString(">Moderación<"))));
    }
}
