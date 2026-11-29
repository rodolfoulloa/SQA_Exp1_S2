package com.duoc.pixelmeet.api.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfToken;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Valida los componentes de seguridad: BCrypt, cookie CSRF endurecida y autenticacion contra la BD. */
class SecurityConfigTest {

    private final SecurityConfig config = new SecurityConfig();

    @Test
    void passwordEncoderUsaBCryptConCosto12() {
        // Arrange
        PasswordEncoder encoder = config.passwordEncoder();

        // Act
        String hash = encoder.encode("Clave1234");

        // Assert
        assertThat(hash).startsWith("$2a$12$");
        assertThat(encoder.matches("Clave1234", hash)).isTrue();
        assertThat(encoder.matches("otra", hash)).isFalse();
    }

    @Test
    void laCookieCsrfEsHttpOnlySecureYSameSiteStrict() {
        // Arrange
        CookieCsrfTokenRepository repo = SecurityConfig.csrfTokenRepository();
        MockHttpServletRequest req = new MockHttpServletRequest();
        MockHttpServletResponse res = new MockHttpServletResponse();

        // Act
        CsrfToken token = repo.generateToken(req);
        repo.saveToken(token, req, res);

        // Assert
        jakarta.servlet.http.Cookie cookie = res.getCookie("XSRF-TOKEN");
        assertThat(token.getHeaderName()).isEqualTo("X-XSRF-TOKEN");
        assertThat(cookie).isNotNull();
        assertThat(cookie.getValue()).isEqualTo(token.getToken());
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getSecure()).isTrue();
        assertThat(cookie.getAttribute("SameSite")).isEqualTo("Strict");
    }

    @Test
    void authenticationManagerValidaLaContrasenaConElEncoder() {
        // Arrange
        PasswordEncoder encoder = config.passwordEncoder();
        UserDetailsService usuarios = mock(UserDetailsService.class);
        when(usuarios.loadUserByUsername("gamer1")).thenReturn(
                User.withUsername("gamer1").password(encoder.encode("Gamer123!")).roles("USER").build());
        AuthenticationManager manager = config.authenticationManager(usuarios, encoder);

        // Act
        Authentication auth = manager.authenticate(new UsernamePasswordAuthenticationToken("gamer1", "Gamer123!"));

        // Assert
        assertThat(auth.isAuthenticated()).isTrue();
        assertThat(auth.getAuthorities()).extracting(Object::toString).contains("ROLE_USER");
        assertThatThrownBy(() -> manager.authenticate(new UsernamePasswordAuthenticationToken("gamer1", "mala")))
                .isInstanceOf(BadCredentialsException.class);
    }
}
