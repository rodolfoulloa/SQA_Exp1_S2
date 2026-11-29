package com.duoc.pixelmeet.web.controller;

import com.duoc.pixelmeet.web.client.ApiDtos.RegistroRequest;
import com.duoc.pixelmeet.web.client.ApiException;
import com.duoc.pixelmeet.web.client.PixelMeetApiClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import org.springframework.validation.BindingResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** [Publica] Valida las pantallas de login y registro, con la API simulada. */
@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PixelMeetApiClient api;

    private static MockHttpServletRequestBuilder registroValido() {
        return post("/registro").with(csrf())
                .param("nombre", "Camila Rojas").param("correo", "camila@pixelmeet.cl")
                .param("password", "Clave1234").param("confirmarPassword", "Clave1234");
    }

    @Test
    void loginYRegistroMuestranSusFormularios() throws Exception {
        // Act + Assert
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("login"));
        mvc.perform(get("/registro"))
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeExists("registroForm"));
    }

    @Test
    void registroValidoCreaLaCuentaYRedirigeAlLogin() throws Exception {
        // Act
        mvc.perform(registroValido())
                .andExpect(redirectedUrl("/login?registrado"));

        // Assert
        verify(api).registrar(new RegistroRequest("Camila Rojas", "camila@pixelmeet.cl", "Clave1234"));
    }

    @Test
    void registroSinContrasenaMuestraErroresSinLlamarALaApi() throws Exception {
        // Arrange
        MockHttpServletRequestBuilder sinClave = post("/registro").with(csrf())
                .param("nombre", "Camila").param("correo", "camila@pixelmeet.cl");

        // Act
        mvc.perform(sinClave)
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeHasFieldErrors("registroForm", "password", "confirmarPassword"));

        // Assert
        verify(api, never()).registrar(any());
    }

    @Test
    void errorDeValidacionConCampoDesconocidoSeMuestraComoGlobal() throws Exception {
        // Arrange
        when(api.registrar(any())).thenThrow(new ApiException(ApiException.Tipo.VALIDACION,
                "No se pudo registrar", Map.of("otro", "Problema general")));

        // Act + Assert
        mvc.perform(registroValido())
                .andExpect(status().isOk())
                .andExpect(view().name("registro"))
                .andExpect(model().attributeErrorCount("registroForm", 1))
                .andExpect(result -> assertThat(((BindingResult) result.getModelAndView().getModel()
                        .get(BindingResult.MODEL_KEY_PREFIX + "registroForm")).getGlobalError().getDefaultMessage())
                        .isEqualTo("No se pudo registrar"));
    }

    @Test
    void errorDeLaApiQueNoEsDeValidacionMuestraLaPaginaDeError() throws Exception {
        // Arrange
        when(api.registrar(any())).thenThrow(new ApiException(ApiException.Tipo.NO_DISPONIBLE, "Caida", Map.of()));

        // Act + Assert
        mvc.perform(registroValido())
                .andExpect(status().isServiceUnavailable())
                .andExpect(view().name("error"));
    }
}
