package com.duoc.pixelmeet.web.controller;

import com.duoc.pixelmeet.web.Datos;
import com.duoc.pixelmeet.web.client.ApiDtos.PerfilRequest;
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
import org.springframework.validation.BindingResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** [Privada] Valida la lectura y actualizacion del perfil, con la API simulada. */
@SpringBootTest
@AutoConfigureMockMvc
class PerfilControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PixelMeetApiClient api;

    @BeforeEach
    void apiSimulada() {
        when(api.perfil(anyString())).thenReturn(Datos.perfil("gamer1"));
    }

    private static MockHttpServletRequestBuilder guardarValido() {
        return post("/perfil").with(authentication(Datos.gamer())).with(csrf())
                .param("nombreUsuario", "cami_rojas").param("avatar", "avatar-1")
                .param("juegos", "Valorant", "Minecraft").param("notifCorreo", "true");
    }

    private static String errorGlobal(org.springframework.test.web.servlet.MvcResult result) {
        BindingResult br = (BindingResult) result.getModelAndView().getModel()
                .get(BindingResult.MODEL_KEY_PREFIX + "perfilForm");
        return br.getGlobalError() == null ? null : br.getGlobalError().getDefaultMessage();
    }

    @Test
    void verCargaElPerfilYLosCatalogos() throws Exception {
        // Act
        mvc.perform(get("/perfil").with(authentication(Datos.gamer())))
                .andExpect(status().isOk())
                .andExpect(view().name("perfil"))
                .andExpect(model().attributeExists("perfil", "perfilForm"))
                .andExpect(model().attribute("juegosDisponibles", Catalogos.JUEGOS))
                .andExpect(model().attribute("avatares", Catalogos.AVATARES));

        // Assert
        verify(api).perfil(Datos.TOKEN_GAMER);
    }

    @Test
    void perfilValidoSeGuardaYRedirige() throws Exception {
        // Act
        mvc.perform(guardarValido())
                .andExpect(redirectedUrl("/perfil"))
                .andExpect(flash().attribute("mensaje", "Perfil actualizado correctamente"));

        // Assert
        verify(api).actualizarPerfil(new PerfilRequest("cami_rojas", "avatar-1", List.of("Valorant", "Minecraft"),
                true, false, false), Datos.TOKEN_GAMER);
    }

    @Test
    void perfilInvalidoMuestraErroresSinLlamarALaApi() throws Exception {
        // Act
        mvc.perform(post("/perfil").with(authentication(Datos.gamer())).with(csrf())
                        .param("nombreUsuario", "a b").param("avatar", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("perfil"))
                .andExpect(model().attributeHasFieldErrors("perfilForm", "nombreUsuario", "avatar"))
                .andExpect(model().attributeExists("perfil"));

        // Assert
        verify(api, never()).actualizarPerfil(any(), anyString());
    }

    @Test
    void errorDeCampoDeLaApiSeMuestraEnElCampo() throws Exception {
        // Arrange
        when(api.actualizarPerfil(any(), anyString())).thenThrow(new ApiException(ApiException.Tipo.VALIDACION,
                "Datos inválidos", Map.of("nombreUsuario", "Ese nombre ya está en uso", "otro", "ignorado")));

        // Act + Assert
        mvc.perform(guardarValido())
                .andExpect(status().isOk())
                .andExpect(view().name("perfil"))
                .andExpect(model().attributeHasFieldErrors("perfilForm", "nombreUsuario"))
                .andExpect(model().attributeErrorCount("perfilForm", 1));
    }

    @Test
    void errorDeLaApiSinCampoConocidoSeMuestraComoGlobal() throws Exception {
        // Arrange
        when(api.actualizarPerfil(any(), anyString())).thenThrow(new ApiException(ApiException.Tipo.VALIDACION,
                "Solicitud inválida", Map.of()));

        // Act + Assert
        mvc.perform(guardarValido())
                .andExpect(status().isOk())
                .andExpect(result -> assertThat(errorGlobal(result)).isEqualTo("Solicitud inválida"));
    }

    @Test
    void errorDeLaApiQueNoEsDeValidacionVaAlManejadorGlobal() throws Exception {
        // Arrange
        when(api.actualizarPerfil(any(), anyString())).thenThrow(new ApiException(ApiException.Tipo.PROHIBIDO,
                "Prohibido", Map.of()));

        // Act + Assert
        mvc.perform(guardarValido())
                .andExpect(status().isForbidden())
                .andExpect(view().name("error"));
    }
}
