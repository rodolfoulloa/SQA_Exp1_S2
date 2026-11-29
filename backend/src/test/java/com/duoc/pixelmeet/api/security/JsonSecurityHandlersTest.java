package com.duoc.pixelmeet.api.security;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Valida las respuestas JSON de seguridad para 401 y 403, y el escape de la ruta recibida. */
class JsonSecurityHandlersTest {

    @Test
    void entryPointResponde401ConHeaderBearer() throws Exception {
        // Arrange
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/perfil");
        MockHttpServletResponse res = new MockHttpServletResponse();

        // Act
        JsonSecurityHandlers.entryPoint().commence(req, res, new InsufficientAuthenticationException("sin token"));

        // Assert
        assertThat(res.getStatus()).isEqualTo(401);
        assertThat(res.getHeader("WWW-Authenticate")).isEqualTo("Bearer");
        assertThat(res.getContentType()).startsWith("application/json");
        String json = res.getContentAsString();
        assertThat((String) JsonPath.read(json, "$.ruta")).isEqualTo("/api/perfil");
        assertThat((Integer) JsonPath.read(json, "$.estado")).isEqualTo(401);
    }

    @Test
    void accessDeniedResponde403YEscapaComillasYBarras() throws Exception {
        // Arrange
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/admin/\"x\\y");
        MockHttpServletResponse res = new MockHttpServletResponse();

        // Act
        JsonSecurityHandlers.accessDenied().handle(req, res, new AccessDeniedException("sin rol"));

        // Assert
        assertThat(res.getStatus()).isEqualTo(403);
        String json = res.getContentAsString();
        assertThat((String) JsonPath.read(json, "$.ruta")).isEqualTo("/api/admin/\"x\\y");
        assertThat((String) JsonPath.read(json, "$.error")).isEqualTo("Forbidden");
    }

    @Test
    void rutaNulaSeEscribeVacia() throws Exception {
        // Arrange
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getRequestURI()).thenReturn(null);
        MockHttpServletResponse res = new MockHttpServletResponse();

        // Act
        JsonSecurityHandlers.accessDenied().handle(req, res, new AccessDeniedException("sin rol"));

        // Assert
        assertThat((String) JsonPath.read(res.getContentAsString(), "$.ruta")).isEmpty();
    }
}
