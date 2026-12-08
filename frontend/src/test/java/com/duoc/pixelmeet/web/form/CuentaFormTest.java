package com.duoc.pixelmeet.web.form;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida las reglas comunes de CuentaForm (nombre, correo y confirmacion) a traves de sus dos subclases. */
class CuentaFormTest {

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

    /** Las dos subclases, cada una con una contrasena valida y su confirmacion. */
    static Stream<Supplier<CuentaForm>> formularios() {
        return Stream.of(
                () -> {
                    RegistroForm f = new RegistroForm();
                    f.setPassword("Clave1234");
                    f.setConfirmarPassword("Clave1234");
                    return f;
                },
                () -> {
                    UsuarioAdminForm f = new UsuarioAdminForm();
                    f.setPassword("Clave1234");
                    f.setConfirmarPassword("Clave1234");
                    return f;
                });
    }

    /** Cada subclase combinada con un valor de nombre o correo y la propiedad que debe rechazarse (o ninguna). */
    static Stream<Arguments> nombresYCorreos() {
        List<Arguments> casos = List.of(
                Arguments.of("Camila Rojas", "camila@pixelmeet.cl", null),
                Arguments.of("Ana", "a@b.cl", null),
                Arguments.of("Jo", "jo@pixelmeet.cl", null),
                Arguments.of("A", "camila@pixelmeet.cl", "nombre"),
                Arguments.of("x".repeat(61), "camila@pixelmeet.cl", "nombre"),
                Arguments.of("Camila 2", "camila@pixelmeet.cl", "nombre"),
                Arguments.of("Camila<script>", "camila@pixelmeet.cl", "nombre"),
                Arguments.of("   ", "camila@pixelmeet.cl", "nombre"),
                Arguments.of("Camila Rojas", "no-es-correo", "correo"),
                Arguments.of("Camila Rojas", "", "correo"),
                Arguments.of("Camila Rojas", "a".repeat(96) + "@x.cl", "correo"));
        return formularios().flatMap(f -> casos.stream()
                .map(c -> Arguments.of(f, c.get()[0], c.get()[1], c.get()[2])));
    }

    @ParameterizedTest
    @MethodSource("nombresYCorreos")
    void nombreYCorreoSeValidanIgualEnAmbosFormularios(Supplier<CuentaForm> crear, String nombre, String correo,
                                                     String propiedadRechazada) {
        // Arrange
        CuentaForm f = crear.get();
        f.setNombre(nombre);
        f.setCorreo(correo);

        // Act
        Set<String> rechazadas = propiedadesRechazadas(f);

        // Assert
        if (propiedadRechazada == null) {
            assertThat(rechazadas).isEmpty();
        } else {
            assertThat(rechazadas).containsExactly(propiedadRechazada);
        }
        assertThat(f.getNombre()).isEqualTo(nombre);
        assertThat(f.getCorreo()).isEqualTo(correo);
    }

    @ParameterizedTest
    @MethodSource("formularios")
    void nombreYCorreoNulosSonObligatorios(Supplier<CuentaForm> crear) {
        // Arrange
        CuentaForm f = crear.get();

        // Act
        Set<String> rechazadas = propiedadesRechazadas(f);

        // Assert
        assertThat(rechazadas).containsExactlyInAnyOrder("nombre", "correo");
    }

    static Stream<Arguments> confirmaciones() {
        List<Arguments> casos = List.of(
                Arguments.of(null, null, false),
                Arguments.of(null, "", false),
                Arguments.of("", null, false),
                Arguments.of("", "", false),
                Arguments.of("Clave1234", "Clave1234", false),
                Arguments.of("Clave1234", "Otra1234", true),
                Arguments.of("Clave1234", "clave1234", true),
                Arguments.of("Clave1234", "", true),
                Arguments.of("Clave1234", null, true),
                Arguments.of(null, "Clave1234", true));
        return Stream.of(RegistroForm.class, UsuarioAdminForm.class).flatMap(tipo -> casos.stream()
                .map(c -> Arguments.of(tipo, c.get()[0], c.get()[1], c.get()[2])));
    }

    @ParameterizedTest
    @MethodSource("confirmaciones")
    void confirmacionNoCoincideTrataNulosComoVaciosYDistingueMayusculas(Class<? extends CuentaForm> tipo,
                                                                      String password, String confirmacion,
                                                                      boolean esperado) {
        // Arrange
        CuentaForm f = conPassword(tipo, password);
        f.setConfirmarPassword(confirmacion);

        // Act
        boolean noCoincide = f.confirmacionNoCoincide();

        // Assert
        assertThat(noCoincide).isEqualTo(esperado);
        assertThat(f.getPassword()).isEqualTo(password);
        assertThat(f.getConfirmarPassword()).isEqualTo(confirmacion);
    }

    @Test
    void confirmacionEmpiezaVaciaEnAmbosFormularios() {
        // Arrange + Act
        CuentaForm registro = new RegistroForm();
        CuentaForm admin = new UsuarioAdminForm();

        // Assert
        assertThat(registro.getConfirmarPassword()).isEmpty();
        assertThat(admin.getConfirmarPassword()).isEmpty();
    }

    private static CuentaForm conPassword(Class<? extends CuentaForm> tipo, String password) {
        if (tipo == RegistroForm.class) {
            RegistroForm r = new RegistroForm();
            r.setPassword(password);
            return r;
        }
        UsuarioAdminForm u = new UsuarioAdminForm();
        u.setPassword(password);
        return u;
    }

    private static Set<String> propiedadesRechazadas(CuentaForm f) {
        Set<ConstraintViolation<CuentaForm>> errores = validador.validate(f);
        return errores.stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
    }
}
