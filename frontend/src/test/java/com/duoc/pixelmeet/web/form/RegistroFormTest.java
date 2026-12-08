package com.duoc.pixelmeet.web.form;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida las reglas de Bean Validation del formulario de registro. */
class RegistroFormTest {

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

    private static RegistroForm valido() {
        RegistroForm f = new RegistroForm();
        f.setNombre("Camila Rojas");
        f.setCorreo("camila@pixelmeet.cl");
        f.setPassword("Clave1234");
        f.setConfirmarPassword("Clave1234");
        return f;
    }

    @Test
    void registroValidoNoTieneErrores() {
        // Arrange
        RegistroForm f = valido();

        // Act
        Set<ConstraintViolation<RegistroForm>> errores = validador.validate(f);

        // Assert
        assertThat(errores).isEmpty();
        assertThat(f.getNombre()).isEqualTo("Camila Rojas");
        assertThat(f.getCorreo()).isEqualTo("camila@pixelmeet.cl");
        assertThat(f.getConfirmarPassword()).isEqualTo(f.getPassword());
    }

    @ParameterizedTest
    @ValueSource(strings = {"corta1", "sinnumeros", "12345678"})
    void contrasenaDebilEsRechazada(String password) {
        // Arrange
        RegistroForm f = valido();
        f.setPassword(password);

        // Act
        Set<ConstraintViolation<RegistroForm>> errores = validador.validate(f);

        // Assert
        assertThat(errores).extracting(v -> v.getPropertyPath().toString()).containsOnly("password");
    }

    @Test
    void correoInvalidoYCamposVaciosSonErrores() {
        // Arrange
        RegistroForm f = new RegistroForm();
        f.setCorreo("no-es-correo");

        // Act
        Set<ConstraintViolation<RegistroForm>> errores = validador.validate(f);

        // Assert
        assertThat(errores).extracting(v -> v.getPropertyPath().toString())
                .contains("nombre", "correo", "password", "confirmarPassword");
    }

    @ParameterizedTest
    @ValueSource(strings = {"A", "Camila99", "Camila_Rojas", "<b>Camila</b>"})
    void nombreSigueLasMismasReglasQueLaApi(String nombre) {
        // Arrange
        RegistroForm f = valido();
        f.setNombre(nombre);

        // Act
        Set<ConstraintViolation<RegistroForm>> errores = validador.validate(f);

        // Assert
        assertThat(errores).extracting(v -> v.getPropertyPath().toString()).containsOnly("nombre");
    }

    @Test
    void confirmacionVaciaEsObligatoriaSoloEnElRegistro() {
        // Arrange
        RegistroForm f = valido();
        f.setConfirmarPassword("");

        // Act
        Set<ConstraintViolation<RegistroForm>> errores = validador.validate(f);

        // Assert
        assertThat(errores).extracting(ConstraintViolation::getMessage).containsExactly("Confirma tu contraseña");
        assertThat(f.confirmacionNoCoincide()).isTrue();
    }

    @Test
    void esUnaCuentaFormConContrasenaPropia() {
        // Arrange
        RegistroForm f = valido();

        // Act
        CuentaForm cuenta = f;

        // Assert
        assertThat(cuenta.getPassword()).isEqualTo("Clave1234");
        assertThat(cuenta.confirmacionNoCoincide()).isFalse();
    }
}
