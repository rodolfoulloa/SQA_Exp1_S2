package com.duoc.pixelmeet.web.config;

import org.apache.catalina.Valve;
import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Valida la redireccion de rutas fuera del context path (y del alias /recetas) hacia /eventos. */
class RedireccionRaizConfigTest {

    private Valve siguiente;
    private Request request;
    private Response response;

    @BeforeEach
    void preparar() {
        siguiente = mock(Valve.class);
        request = mock(Request.class);
        response = mock(Response.class);
    }

    private RedireccionRaizConfig.RedireccionValve valve(String contextPath) {
        RedireccionRaizConfig.RedireccionValve v = new RedireccionRaizConfig.RedireccionValve(contextPath);
        v.setNext(siguiente);
        return v;
    }

    @Test
    void conContextPathSeAgregaLaValvula() {
        // Arrange
        TomcatServletWebServerFactory factory = new TomcatServletWebServerFactory();

        // Act
        new RedireccionRaizConfig().redireccionRaiz("/eventos").customize(factory);

        // Assert
        assertThat(factory.getEngineValves()).hasSize(1)
                .first().isInstanceOf(RedireccionRaizConfig.RedireccionValve.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "/"})
    void sinContextPathNoSeAgregaLaValvula(String contextPath) {
        // Arrange
        TomcatServletWebServerFactory factory = new TomcatServletWebServerFactory();

        // Act
        new RedireccionRaizConfig().redireccionRaiz(contextPath).customize(factory);

        // Assert
        assertThat(factory.getEngineValves()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/eventos", "/eventos/home"})
    void rutasDentroDelSitioContinuan(String uri) throws Exception {
        // Arrange
        when(request.getDecodedRequestURI()).thenReturn(uri);

        // Act
        valve("/eventos/").invoke(request, response);

        // Assert
        verify(siguiente).invoke(request, response);
        verify(response, never()).setStatus(302);
    }

    @Test
    void peticionSinUriContinua() throws Exception {
        // Arrange
        when(request.getDecodedRequestURI()).thenReturn(null);

        // Act
        valve("/eventos").invoke(request, response);

        // Assert
        verify(siguiente).invoke(request, response);
    }

    @ParameterizedTest
    @CsvSource(value = {
            "/, NULL, /eventos/",
            "/home, x=1, /eventos/home?x=1",
            "/home, '', /eventos/home",
            "/recetas, NULL, /eventos/",
            "/recetas/login, NULL, /eventos/login",
            "//otro-sitio.com, NULL, /eventos/"}, nullValues = "NULL")
    void rutasFueraDelSitioRedirigen(String uri, String query, String destino) throws Exception {
        // Arrange
        when(request.getDecodedRequestURI()).thenReturn(uri);
        when(request.getRequestURI()).thenReturn(uri);
        when(request.getQueryString()).thenReturn(query);

        // Act
        valve("/eventos").invoke(request, response);

        // Assert
        verify(response).setStatus(302);
        verify(response).setHeader("Location", destino);
        verify(siguiente, never()).invoke(request, response);
    }
}
