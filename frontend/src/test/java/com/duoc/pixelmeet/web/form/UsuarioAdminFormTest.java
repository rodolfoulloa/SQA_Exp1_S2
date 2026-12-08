package com.duoc.pixelmeet.web.form;

import com.duoc.pixelmeet.web.client.ApiDtos.Usuario;
import com.duoc.pixelmeet.web.client.ApiDtos.UsuarioAdminRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida el formulario de administracion de usuarios: carga, conversion, confirmacion y reglas. */
class UsuarioAdminFormTest {

    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void crearValidador() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void cerrarValidador() {
        fabrica.close();
    }

    @Test
    void desdeUnAdministradorMarcaElRol() {
        // Arrange
        Usuario u = new Usuario(1L, "admin", "admin@pixelmeet.cl", "Administrador", false, List.of("ADMIN", "USER"));

        // Act
        UsuarioAdminForm f = UsuarioAdminForm.desde(u);

        // Assert
        assertThat(f.getNombre()).isEqualTo("Administrador");
        assertThat(f.getCorreo()).isEqualTo("admin@pixelmeet.cl");
        assertThat(f.isAdmin()).isTrue();
        assertThat(f.isActivo()).isFalse();
        assertThat(f.getPassword()).isEmpty();
    }

    @Test
    void desdeUnUsuarioSinRolesNoEsAdmin() {
        // Arrange
        Usuario u = new Usuario(2L, "gamer1", "g@pixelmeet.cl", "Camila", true, null);

        // Act
        UsuarioAdminForm f = UsuarioAdminForm.desde(u);

        // Assert
        assertThat(f.isAdmin()).isFalse();
        assertThat(f.isActivo()).isTrue();
    }

    @Test
    void aRequestConContrasenaNulaEnviaTextoVacio() {
        // Arrange
        UsuarioAdminForm f = new UsuarioAdminForm();
        f.setNombre("Camila");
        f.setCorreo("g@pixelmeet.cl");
        f.setPassword(null);
        f.setAdmin(true);
        f.setActivo(false);

        // Act
        UsuarioAdminRequest r = f.aRequest();

        // Assert
        assertThat(r.password()).isEmpty();
        assertThat(r.admin()).isTrue();
        assertThat(r.activo()).isFalse();
        assertThat(r.nombre()).isEqualTo("Camila");
        assertThat(r.correo()).isEqualTo("g@pixelmeet.cl");
    }

    @Test
    void aRequestConservaLaContrasenaEscrita() {
        // Arrange
        UsuarioAdminForm f = new UsuarioAdminForm();
        f.setPassword("Clave1234");

        // Act
        UsuarioAdminRequest r = f.aRequest();

        // Assert
        assertThat(r.password()).isEqualTo("Clave1234");
    }

    @ParameterizedTest
    @CsvSource(value = {"NULL, NULL, false", "NULL, '', false", "'', NULL, false", "Clave1234, Clave1234, false",
            "Clave1234, Otra1234, true", "NULL, Clave1234, true"}, nullValues = "NULL")
    void confirmacionNoCoincideTrataNulosComoVacios(String password, String confirmacion, boolean esperado) {
        // Arrange
        UsuarioAdminForm f = new UsuarioAdminForm();
        f.setPassword(password);
        f.setConfirmarPassword(confirmacion);

        // Act
        boolean noCoincide = f.confirmacionNoCoincide();

        // Assert
        assertThat(noCoincide).isEqualTo(esperado);
        assertThat(f.getConfirmarPassword()).isEqualTo(confirmacion);
    }

    @Test
    void datosInvalidosGeneranErrores() {
        // Arrange
        UsuarioAdminForm f = new UsuarioAdminForm();
        f.setNombre("X1");
        f.setCorreo("no-es-correo");
        f.setPassword("debil");

        // Act
        Set<ConstraintViolation<UsuarioAdminForm>> errores = validador.validate(f);

        // Assert
        assertThat(errores).extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder("nombre", "correo", "password");
    }

    @Test
    void contrasenaVaciaEsValidaAlEditar() {
        // Arrange
        UsuarioAdminForm f = new UsuarioAdminForm();
        f.setNombre("Camila Rojas");
        f.setCorreo("g@pixelmeet.cl");

        // Act
        Set<ConstraintViolation<UsuarioAdminForm>> errores = validador.validate(f);

        // Assert
        assertThat(errores).isEmpty();
    }

    @Test
    void confirmacionVaciaNoEsErrorDeValidacionAlEditar() {
        // Arrange
        UsuarioAdminForm f = new UsuarioAdminForm();
        f.setNombre("Camila Rojas");
        f.setCorreo("g@pixelmeet.cl");
        f.setConfirmarPassword(null);

        // Act
        Set<ConstraintViolation<UsuarioAdminForm>> errores = validador.validate(f);

        // Assert
        assertThat(errores).isEmpty();
        assertThat(f.confirmacionNoCoincide()).isFalse();
        assertThat(f).isInstanceOf(CuentaForm.class);
    }
}
