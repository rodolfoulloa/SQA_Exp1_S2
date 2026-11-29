package com.duoc.pixelmeet.api.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida las reglas del formulario de registro (nombre, correo y contrasena segura). */
class RegistroRequestTest {

    @Test
    void datosInvalidosSeRechazanPorCampo() {
        try (ValidatorFactory fabrica = Validation.buildDefaultValidatorFactory()) {
            // Arrange
            RegistroRequest req = new RegistroRequest("<b>", "no-es-correo", "solotexto");

            // Act
            Set<ConstraintViolation<RegistroRequest>> errores = fabrica.getValidator().validate(req);

            // Assert
            assertThat(errores).extracting(v -> v.getPropertyPath().toString())
                    .containsExactlyInAnyOrder("nombre", "correo", "password");
        }
    }

    @Test
    void registroCorrectoEsValido() {
        try (ValidatorFactory fabrica = Validation.buildDefaultValidatorFactory()) {
            // Arrange
            RegistroRequest req = new RegistroRequest("Ana Pérez", "ana@correo.cl", "Clave1234");

            // Act
            Set<ConstraintViolation<RegistroRequest>> errores = fabrica.getValidator().validate(req);

            // Assert
            assertThat(errores).isEmpty();
        }
    }
}
