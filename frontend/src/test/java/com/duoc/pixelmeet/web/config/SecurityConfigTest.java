package com.duoc.pixelmeet.web.config;

import com.duoc.pixelmeet.web.Datos;
import com.duoc.pixelmeet.web.client.ApiException;
import com.duoc.pixelmeet.web.client.PixelMeetApiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Valida la cadena de seguridad con HTTPS activo: redireccion de HTTP a HTTPS, HSTS, cabeceras,
 * control de acceso por rol y el manejador de fallos de login.
 */
@SpringBootTest(properties = "app.https.enabled=true")
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ApplicationContext contexto;

    @MockitoBean
    private PixelMeetApiClient api;

    @BeforeEach
    void apiSimulada() {
        when(api.home()).thenReturn(Datos.home());
    }

    /** Simula una peticion que llega por HTTPS (puerto 443). */
    private static RequestPostProcessor https() {
        return request -> {
            request.setScheme("https");
            request.setServerPort(443);
            request.setSecure(true);
            return request;
        };
    }

    @Test
    void conHttpsActivoSeRegistraElConectorHttp() {
        // Act
        HttpsConfig config = contexto.getBean(HttpsConfig.class);

        // Assert
        assertThat(config).isNotNull();
    }

    @Test
    void peticionHttpSeRedirigeAHttps() throws Exception {
        // Act + Assert
        mvc.perform(get("/home"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("https://localhost/home"));
    }

    @Test
    void peticionHttpsIncluyeHstsYCabecerasDeSeguridad() throws Exception {
        // Act + Assert
        mvc.perform(get("/home").with(https()))
                .andExpect(status().isOk())
                .andExpect(header().string("Strict-Transport-Security", containsString("max-age=31536000")))
                .andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Cross-Origin-Opener-Policy", "same-origin"));
    }

    @Test
    void rutasPrivadasExigenRol() throws Exception {
        // Act + Assert
        mvc.perform(get("/perfil").with(https()))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin/usuarios").with(https()).with(authentication(Datos.gamer())))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @CsvSource({"DEMASIADOS_INTENTOS, /login?bloqueado", "NO_DISPONIBLE, /login?servicio",
            "NO_AUTENTICADO, /login?error"})
    void falloDeLoginRedirigeConElMotivo(ApiException.Tipo tipo, String destino) throws Exception {
        // Arrange
        when(api.login(anyString(), anyString())).thenThrow(new ApiException(tipo, "Mensaje", Map.of()));

        // Act + Assert
        mvc.perform(post("/login").with(https()).with(csrf()).param("username", "gamer1").param("password", "x"))
                .andExpect(redirectedUrl(destino));
    }

    @Test
    void logoutCierraLaSesion() throws Exception {
        // Act + Assert
        mvc.perform(post("/logout").with(https()).with(csrf()).with(authentication(Datos.gamer())))
                .andExpect(redirectedUrl("/login?logout"));
    }
}
