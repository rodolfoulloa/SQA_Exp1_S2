package com.duoc.pixelmeet.api.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Valida que el filtro autentique solo con un JWT valido de un usuario existente y activo. */
@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;
    @Mock
    private UserDetailsService userDetailsService;

    private JwtAuthenticationFilter filtro;
    private MockHttpServletRequest req;
    private MockHttpServletResponse res;
    private MockFilterChain cadena;

    @BeforeEach
    void preparar() {
        SecurityContextHolder.clearContext();
        filtro = new JwtAuthenticationFilter(jwtService, userDetailsService);
        req = new MockHttpServletRequest("GET", "/api/perfil");
        res = new MockHttpServletResponse();
        cadena = new MockFilterChain();
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private static Authentication actual() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    @Test
    void sinHeaderLaPeticionSigueAnonima() throws Exception {
        // Arrange (sin header Authorization)

        // Act
        filtro.doFilter(req, res, cadena);

        // Assert
        assertThat(actual()).isNull();
        assertThat(cadena.getRequest()).isSameAs(req);
        verifyNoInteractions(jwtService);
    }

    @Test
    void headerQueNoEsBearerSeIgnora() throws Exception {
        // Arrange
        req.addHeader("Authorization", "Basic dXN1YXJpbzpjbGF2ZQ==");

        // Act
        filtro.doFilter(req, res, cadena);

        // Assert
        assertThat(actual()).isNull();
        verifyNoInteractions(jwtService);
    }

    @Test
    void siYaHayAutenticacionNoSeValidaElToken() throws Exception {
        // Arrange
        TestingAuthenticationToken previa = new TestingAuthenticationToken("otro", null, "ROLE_USER");
        SecurityContextHolder.getContext().setAuthentication(previa);
        req.addHeader("Authorization", "Bearer token");

        // Act
        filtro.doFilter(req, res, cadena);

        // Assert
        assertThat(actual()).isSameAs(previa);
        verifyNoInteractions(jwtService);
    }

    @Test
    void tokenInvalidoNoAutentica() throws Exception {
        // Arrange
        req.addHeader("Authorization", "Bearer invalido");
        when(jwtService.validar("invalido")).thenReturn(Optional.empty());

        // Act
        filtro.doFilter(req, res, cadena);

        // Assert
        assertThat(actual()).isNull();
        verify(userDetailsService, never()).loadUserByUsername(any());
    }

    @Test
    void tokenValidoDeUsuarioActivoAutenticaConSusRoles() throws Exception {
        // Arrange
        req.addHeader("Authorization", "Bearer  valido ");
        when(jwtService.validar("valido")).thenReturn(Optional.of("gamer1"));
        when(userDetailsService.loadUserByUsername("gamer1"))
                .thenReturn(User.withUsername("gamer1").password("x").roles("USER").build());

        // Act
        filtro.doFilter(req, res, cadena);

        // Assert
        assertThat(actual()).isNotNull();
        assertThat(actual().getName()).isEqualTo("gamer1");
        assertThat(actual().getAuthorities()).extracting(Object::toString).containsExactly("ROLE_USER");
        assertThat(actual().getDetails()).isNotNull();
    }

    @Test
    void tokenValidoDeUsuarioDesactivadoNoAutentica() throws Exception {
        // Arrange
        req.addHeader("Authorization", "Bearer valido");
        when(jwtService.validar("valido")).thenReturn(Optional.of("gamer1"));
        when(userDetailsService.loadUserByUsername("gamer1"))
                .thenReturn(User.withUsername("gamer1").password("x").roles("USER").disabled(true).build());

        // Act
        filtro.doFilter(req, res, cadena);

        // Assert
        assertThat(actual()).isNull();
    }

    @Test
    void tokenDeUsuarioEliminadoLimpiaElContexto() throws Exception {
        // Arrange
        req.addHeader("Authorization", "Bearer valido");
        when(jwtService.validar("valido")).thenReturn(Optional.of("borrado"));
        when(userDetailsService.loadUserByUsername("borrado")).thenThrow(new UsernameNotFoundException("no"));

        // Act
        filtro.doFilter(req, res, cadena);

        // Assert
        assertThat(actual()).isNull();
        assertThat(cadena.getRequest()).isSameAs(req);
    }
}
