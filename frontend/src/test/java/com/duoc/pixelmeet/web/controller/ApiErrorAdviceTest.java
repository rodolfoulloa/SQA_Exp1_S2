package com.duoc.pixelmeet.web.controller;

import com.duoc.pixelmeet.web.Datos;
import com.duoc.pixelmeet.web.client.ApiException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.ExtendedModelMap;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que cada error de la API se convierta en la pagina y el estado HTTP adecuados. */
class ApiErrorAdviceTest {

    private final ApiErrorAdvice advice = new ApiErrorAdvice();

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private static ApiException error(ApiException.Tipo tipo) {
        return new ApiException(tipo, "Mensaje interno", Map.of());
    }

    @ParameterizedTest
    @CsvSource({"NO_ENCONTRADO, 404", "PROHIBIDO, 403", "VALIDACION, 400", "NO_DISPONIBLE, 503",
            "DEMASIADOS_INTENTOS, 503"})
    void cadaTipoDeErrorMuestraLaPaginaDeErrorConSuEstado(ApiException.Tipo tipo, int estado) {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        ExtendedModelMap model = new ExtendedModelMap();

        // Act
        String vista = advice.manejar(error(tipo), request, response, model);

        // Assert
        assertThat(vista).isEqualTo("error");
        assertThat(response.getStatus()).isEqualTo(estado);
        assertThat(model.getAttribute("status")).isEqualTo(estado);
    }

    @Test
    void tokenVencidoCierraLaSesionYPideLoginNuevamente() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);
        SecurityContextHolder.getContext().setAuthentication(Datos.gamer());

        // Act
        String vista = advice.manejar(error(ApiException.Tipo.NO_AUTENTICADO), request,
                new MockHttpServletResponse(), new ExtendedModelMap());

        // Assert
        assertThat(vista).isEqualTo("redirect:/login?expirado");
        assertThat(session.isInvalid()).isTrue();
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void tokenVencidoSinSesionTambienRedirigeAlLogin() {
        // Arrange
        MockHttpServletRequest request = new MockHttpServletRequest();

        // Act
        String vista = advice.manejar(error(ApiException.Tipo.NO_AUTENTICADO), request,
                new MockHttpServletResponse(), new ExtendedModelMap());

        // Assert
        assertThat(vista).isEqualTo("redirect:/login?expirado");
        assertThat(request.getSession(false)).isNull();
    }
}
