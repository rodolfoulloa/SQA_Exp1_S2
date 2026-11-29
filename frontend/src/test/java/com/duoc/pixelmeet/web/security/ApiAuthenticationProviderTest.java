package com.duoc.pixelmeet.web.security;

import com.duoc.pixelmeet.web.client.ApiDtos.LoginResponse;
import com.duoc.pixelmeet.web.client.ApiException;
import com.duoc.pixelmeet.web.client.PixelMeetApiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Valida la autenticacion delegada en la API y la traduccion de sus errores. */
class ApiAuthenticationProviderTest {

    private PixelMeetApiClient api;
    private ApiAuthenticationProvider provider;

    @BeforeEach
    void preparar() {
        api = mock(PixelMeetApiClient.class);
        provider = new ApiAuthenticationProvider(api);
    }

    @Test
    void credencialesCorrectasConstruyenLaAutenticacionConElJwt() {
        // Arrange
        Instant expira = Instant.now().plusSeconds(3600);
        when(api.login("gamer1", "Clave1234")).thenReturn(
                new LoginResponse("jwt", "Bearer", expira, "gamer1", "Camila", List.of("USER", "ADMIN")));

        // Act
        Authentication auth = provider.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("  gamer1  ", "Clave1234"));

        // Assert
        assertThat(auth.isAuthenticated()).isTrue();
        assertThat(auth.getCredentials()).isNull();
        assertThat(auth.getPrincipal()).isInstanceOfSatisfying(ApiUser.class, u -> {
            assertThat(u.token()).isEqualTo("jwt");
            assertThat(u.expiraEn()).isEqualTo(expira);
        });
        assertThat(auth.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_USER", "ROLE_ADMIN");
    }

    @ParameterizedTest
    @CsvSource(value = {"NULL, clave", "gamer1, NULL", "'  ', clave", "gamer1, ''"}, nullValues = "NULL")
    void credencialesIncompletasNoLlamanALaApi(String usuario, String clave) {
        // Arrange
        Authentication intento = new TestingAuthenticationToken(usuario, clave);

        // Act + Assert
        assertThatThrownBy(() -> provider.authenticate(intento)).isInstanceOf(BadCredentialsException.class);
        verify(api, never()).login(anyString(), anyString());
    }

    @Test
    void autenticacionSinNombreNoLlamaALaApi() {
        // Arrange
        Authentication intento = mock(Authentication.class);
        when(intento.getName()).thenReturn(null);
        when(intento.getCredentials()).thenReturn("Clave1234");

        // Act + Assert
        assertThatThrownBy(() -> provider.authenticate(intento)).isInstanceOf(BadCredentialsException.class);
        verify(api, never()).login(anyString(), anyString());
    }

    @ParameterizedTest
    @CsvSource({"NO_AUTENTICADO, org.springframework.security.authentication.BadCredentialsException",
            "VALIDACION, org.springframework.security.authentication.BadCredentialsException",
            "DEMASIADOS_INTENTOS, org.springframework.security.authentication.LockedException",
            "NO_DISPONIBLE, org.springframework.security.authentication.AuthenticationServiceException",
            "PROHIBIDO, org.springframework.security.authentication.AuthenticationServiceException"})
    void erroresDeLaApiSeTraducenAExcepcionesDeSeguridad(ApiException.Tipo tipo, Class<?> esperada) {
        // Arrange
        when(api.login(anyString(), anyString())).thenThrow(new ApiException(tipo, "Mensaje", Map.of()));
        Authentication intento = UsernamePasswordAuthenticationToken.unauthenticated("gamer1", "Clave1234");

        // Act + Assert
        assertThatThrownBy(() -> provider.authenticate(intento)).isInstanceOf(esperada);
    }

    @Test
    void soloSoportaUsuarioYContrasena() {
        // Arrange + Act
        boolean soportaUsuario = provider.supports(UsernamePasswordAuthenticationToken.class);
        boolean soportaOtro = provider.supports(TestingAuthenticationToken.class);

        // Assert
        assertThat(soportaUsuario).isTrue();
        assertThat(soportaOtro).isFalse();
    }
}
