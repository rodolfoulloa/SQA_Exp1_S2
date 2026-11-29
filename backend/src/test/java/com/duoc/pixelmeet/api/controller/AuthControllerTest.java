package com.duoc.pixelmeet.api.controller;

import com.duoc.pixelmeet.api.dto.CsrfDto;
import com.duoc.pixelmeet.api.dto.LoginRequest;
import com.duoc.pixelmeet.api.dto.LoginResponse;
import com.duoc.pixelmeet.api.dto.RegistroRequest;
import com.duoc.pixelmeet.api.dto.UsuarioDto;
import com.duoc.pixelmeet.api.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.web.csrf.DefaultCsrfToken;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** Valida que el controlador de autenticacion delegue en AuthService y entregue el token CSRF. */
@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController controller;

    private static final UsuarioDto GAMER1 = new UsuarioDto(2L, "gamer1", "gamer1@pixelmeet.cl", "Camila Rojas",
            true, List.of("USER"));

    @Test
    void csrfDevuelveElHeaderYElValorDelToken() {
        // Arrange
        DefaultCsrfToken token = new DefaultCsrfToken("X-XSRF-TOKEN", "_csrf", "valor-123");

        // Act
        CsrfDto dto = controller.csrf(token);

        // Assert
        assertThat(dto.header()).isEqualTo("X-XSRF-TOKEN");
        assertThat(dto.token()).isEqualTo("valor-123");
    }

    @Test
    void loginDelegaEnElServicio() {
        // Arrange
        LoginRequest req = new LoginRequest("gamer1", "Gamer123!");
        LoginResponse esperada = new LoginResponse("jwt", "Bearer", Instant.now(), "gamer1", "Camila Rojas",
                List.of("USER"));
        when(authService.login(req)).thenReturn(esperada);

        // Act
        LoginResponse res = controller.login(req);

        // Assert
        assertThat(res).isSameAs(esperada);
    }

    @Test
    void registrarDelegaEnElServicio() {
        // Arrange
        RegistroRequest req = new RegistroRequest("Camila Rojas", "gamer1@pixelmeet.cl", "Gamer123!");
        when(authService.registrar(req)).thenReturn(GAMER1);

        // Act
        UsuarioDto res = controller.registrar(req);

        // Assert
        assertThat(res).isEqualTo(GAMER1);
    }

    @Test
    void meUsaElUsuarioDelToken() {
        // Arrange
        when(authService.actual("gamer1")).thenReturn(GAMER1);

        // Act
        UsuarioDto res = controller.me(new TestingAuthenticationToken("gamer1", null));

        // Assert
        assertThat(res.username()).isEqualTo("gamer1");
    }
}
