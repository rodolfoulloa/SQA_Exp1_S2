package com.duoc.pixelmeet.api.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida la peticion de administracion de usuarios: contrasena opcional y estado activo por defecto. */
class UsuarioAdminRequestTest {

    private static UsuarioAdminRequest req(String password, Boolean activo) {
        return new UsuarioAdminRequest("Ana Perez", "ana@correo.cl", password, false, activo);
    }

    @Test
    void tienePasswordSoloSiNoEsNulaNiVacia() {
        // Arrange
        UsuarioAdminRequest nula = req(null, true);
        UsuarioAdminRequest vacia = req("", true);
        UsuarioAdminRequest conClave = req("Clave1234", true);

        // Act
        boolean resultadoNula = nula.tienePassword();
        boolean resultadoVacia = vacia.tienePassword();
        boolean resultadoConClave = conClave.tienePassword();

        // Assert
        assertThat(resultadoNula).isFalse();
        assertThat(resultadoVacia).isFalse();
        assertThat(resultadoConClave).isTrue();
    }

    @Test
    void sinIndicarActivoLaCuentaQuedaActiva() {
        // Arrange
        UsuarioAdminRequest sinIndicar = req("", null);
        UsuarioAdminRequest activa = req("", true);
        UsuarioAdminRequest inactiva = req("", false);

        // Act / Assert
        assertThat(sinIndicar.estaActivo()).isTrue();
        assertThat(activa.estaActivo()).isTrue();
        assertThat(inactiva.estaActivo()).isFalse();
    }

    @Test
    void contrasenaVaciaEsValidaPeroUnaDebilNo() {
        try (ValidatorFactory fabrica = Validation.buildDefaultValidatorFactory()) {
            // Arrange
            UsuarioAdminRequest vacia = req("", true);
            UsuarioAdminRequest debil = req("1234", true);

            // Act
            Set<ConstraintViolation<UsuarioAdminRequest>> erroresVacia = fabrica.getValidator().validate(vacia);
            Set<ConstraintViolation<UsuarioAdminRequest>> erroresDebil = fabrica.getValidator().validate(debil);

            // Assert
            assertThat(erroresVacia).isEmpty();
            assertThat(erroresDebil).extracting(v -> v.getPropertyPath().toString()).containsExactly("password");
        }
    }

    @Test
    void nombreAceptaApostrofeTipograficoYAcentosCombinadosPeroNoSimbolos() {
        try (ValidatorFactory fabrica = Validation.buildDefaultValidatorFactory()) {
            // Arrange
            UsuarioAdminRequest apostrofe = new UsuarioAdminRequest("Seo-yeon O’Brien", "seo@correo.cl", "", false, true);
            UsuarioAdminRequest combinado = new UsuarioAdminRequest("Zoë Müller", "zoe@correo.cl", "", false, true);
            UsuarioAdminRequest simbolos = new UsuarioAdminRequest("<script>", "x@correo.cl", "", false, true);

            // Act
            Set<ConstraintViolation<UsuarioAdminRequest>> erroresApostrofe = fabrica.getValidator().validate(apostrofe);
            Set<ConstraintViolation<UsuarioAdminRequest>> erroresCombinado = fabrica.getValidator().validate(combinado);
            Set<ConstraintViolation<UsuarioAdminRequest>> erroresSimbolos = fabrica.getValidator().validate(simbolos);

            // Assert
            assertThat(erroresApostrofe).isEmpty();
            assertThat(erroresCombinado).isEmpty();
            assertThat(erroresSimbolos).extracting(v -> v.getPropertyPath().toString()).containsExactly("nombre");
        }
    }
}
