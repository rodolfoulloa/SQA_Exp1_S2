package com.duoc.pixelmeet.web.controller;

import com.duoc.pixelmeet.web.Datos;
import com.duoc.pixelmeet.web.client.ApiException;
import com.duoc.pixelmeet.web.client.PixelMeetApiClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** [Publica] Valida la pagina de inicio con la API disponible y con la API caida. */
@SpringBootTest
@AutoConfigureMockMvc
class HomeControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PixelMeetApiClient api;

    @Test
    void inicioMuestraLosEventosDeLaApi() throws Exception {
        // Arrange
        when(api.home()).thenReturn(Datos.home());

        // Act + Assert
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(model().attribute("recientes", hasSize(1)))
                .andExpect(model().attribute("populares", hasSize(1)))
                .andExpect(model().attribute("banners", hasSize(1)))
                .andExpect(model().attribute("compartidos", hasSize(1)))
                .andExpect(model().attributeDoesNotExist("avisoServicio"));
    }

    @Test
    void conLaApiCaidaSeMuestraElInicioVacioConAviso() throws Exception {
        // Arrange
        when(api.home()).thenThrow(new ApiException(ApiException.Tipo.NO_DISPONIBLE, "Caida", Map.of()));

        // Act + Assert
        mvc.perform(get("/home"))
                .andExpect(status().isOk())
                .andExpect(view().name("home"))
                .andExpect(model().attribute("avisoServicio", true))
                .andExpect(model().attribute("recientes", hasSize(0)))
                .andExpect(model().attribute("compartidos", hasSize(0)));
    }
}
