package com.duoc.pixelmeet.api.service;

import com.duoc.pixelmeet.api.dto.LoginRequest;
import com.duoc.pixelmeet.api.dto.LoginResponse;
import com.duoc.pixelmeet.api.dto.RegistroRequest;
import com.duoc.pixelmeet.api.dto.UsuarioDto;
import com.duoc.pixelmeet.api.exception.ConflictoException;
import com.duoc.pixelmeet.api.exception.DemasiadosIntentosException;
import com.duoc.pixelmeet.api.model.Rol;
import com.duoc.pixelmeet.api.model.Usuario;
import com.duoc.pixelmeet.api.repository.RolRepository;
import com.duoc.pixelmeet.api.repository.UsuarioRepository;
import com.duoc.pixelmeet.api.security.JwtService;
import com.duoc.pixelmeet.api.security.LoginAttemptService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Valida el login con bloqueo por intentos, el registro de cuentas y la consulta del usuario actual. */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;
    @Mock
    private LoginAttemptService intentos;
    @Mock
    private UsuarioRepository usuarios;
    @Mock
    private RolRepository roles;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AliasUsuarios alias;

    @InjectMocks
    private AuthService servicio;

    private static Usuario gamer1() {
        Usuario u = new Usuario("gamer1", "gamer1@pixelmeet.cl", "hash", "Camila Rojas", "camirojas");
        u.agregarRol(new Rol(Rol.USER));
        return u;
    }

    @Test
    void loginBloqueadoLanzaDemasiadosIntentosSinAutenticar() {
        // Arrange
        when(intentos.estaBloqueado("gamer1")).thenReturn(true);

        // Act / Assert
        assertThatThrownBy(() -> servicio.login(new LoginRequest(" gamer1 ", "x")))
                .isInstanceOf(DemasiadosIntentosException.class);
        verifyNoInteractions(authenticationManager);
    }

    @Test
    void loginConClaveIncorrectaRegistraElFallo() {
        // Arrange
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("mala"));

        // Act / Assert
        assertThatThrownBy(() -> servicio.login(new LoginRequest("gamer1", "mala")))
                .isInstanceOf(BadCredentialsException.class);
        verify(intentos).falla("gamer1");
        verify(intentos, never()).exito(any());
    }

    @Test
    void loginCorrectoEmiteElTokenYReiniciaLosIntentos() {
        // Arrange
        UserDetails user = User.withUsername("gamer1").password("hash").roles("USER").build();
        Instant expira = Instant.parse("2026-11-01T13:00:00Z");
        when(authenticationManager.authenticate(any()))
                .thenReturn(new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
        when(jwtService.generar(user)).thenReturn(new JwtService.TokenEmitido("jwt", expira));
        when(usuarios.findByUsernameIgnoreCase("gamer1")).thenReturn(Optional.of(gamer1()));

        // Act
        LoginResponse res = servicio.login(new LoginRequest("gamer1", "Gamer123!"));

        // Assert
        assertThat(res.token()).isEqualTo("jwt");
        assertThat(res.tipo()).isEqualTo("Bearer");
        assertThat(res.expiraEn()).isEqualTo(expira);
        assertThat(res.nombre()).isEqualTo("Camila Rojas");
        assertThat(res.roles()).containsExactly("USER");
        verify(intentos).exito("gamer1");
    }

    @Test
    void registrarConCorreoExistenteLanzaConflicto() {
        // Arrange
        when(usuarios.existsByUsernameIgnoreCaseOrEmailIgnoreCase("ana@correo.cl", "ana@correo.cl")).thenReturn(true);

        // Act / Assert
        assertThatThrownBy(() -> servicio.registrar(new RegistroRequest("Ana", " ANA@correo.cl", "Clave1234")))
                .isInstanceOf(ConflictoException.class);
        verify(usuarios, never()).save(any());
    }

    @Test
    void registrarCreaLaCuentaConRolUserYCorreoComoLogin() {
        // Arrange
        when(passwordEncoder.encode("Clave1234")).thenReturn("hash");
        when(alias.disponible("ana@correo.cl")).thenReturn("ana");
        when(roles.findByNombre(Rol.USER)).thenReturn(Optional.of(new Rol(Rol.USER)));
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        UsuarioDto dto = servicio.registrar(new RegistroRequest(" Ana Pérez ", "Ana@Correo.cl", "Clave1234"));

        // Assert
        assertThat(dto.username()).isEqualTo("ana@correo.cl");
        assertThat(dto.nombre()).isEqualTo("Ana Pérez");
        assertThat(dto.roles()).containsExactly("USER");
    }

    @Test
    void actualDevuelveElUsuarioOFallaSiNoExiste() {
        // Arrange
        when(usuarios.findByUsernameIgnoreCase("gamer1")).thenReturn(Optional.of(gamer1()));
        when(usuarios.findByUsernameIgnoreCase("nadie")).thenReturn(Optional.empty());

        // Act
        UsuarioDto dto = servicio.actual("gamer1");

        // Assert
        assertThat(dto.email()).isEqualTo("gamer1@pixelmeet.cl");
        assertThatThrownBy(() -> servicio.actual("nadie")).isInstanceOf(NoSuchElementException.class);
    }
}
