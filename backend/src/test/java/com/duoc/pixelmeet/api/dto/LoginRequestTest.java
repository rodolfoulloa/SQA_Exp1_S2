package com.duoc.pixelmeet.api.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que el login exija usuario y contrasena dentro de los largos permitidos. */
class LoginRequestTest {

    @Test
    void usuarioVacioYContrasenaLargaNoSonValidos() {
        try (ValidatorFactory fabrica = Validation.buildDefaultValidatorFactory()) {
            // Arrange
            LoginRequest invalido = new LoginRequest("", "x".repeat(65));
            LoginRequest valido = new LoginRequest("gamer1", "Gamer123!");

            // Act
            Set<ConstraintViolation<LoginRequest>> errores = fabrica.getValidator().validate(invalido);

            // Assert
            assertThat(errores).extracting(v -> v.getPropertyPath().toString())
                    .containsExactlyInAnyOrder("username", "password");
            assertThat(fabrica.getValidator().validate(valido)).isEmpty();
        }
    }
}
