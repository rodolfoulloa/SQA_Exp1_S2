package com.duoc.pixelmeet.api.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida las reglas del formulario de perfil (alias, avatar y cantidad de juegos). */
class PerfilRequestTest {

    @Test
    void aliasConEspaciosSinAvatarYDemasiadosJuegosNoSonValidos() {
        try (ValidatorFactory fabrica = Validation.buildDefaultValidatorFactory()) {
            // Arrange
            PerfilRequest req = new PerfilRequest("con espacios", "", Collections.nCopies(13, "Valorant"),
                    true, false, null);

            // Act
            Set<ConstraintViolation<PerfilRequest>> errores = fabrica.getValidator().validate(req);

            // Assert
            assertThat(errores).extracting(v -> v.getPropertyPath().toString())
                    .containsExactlyInAnyOrder("nombreUsuario", "avatar", "juegos");
        }
    }

    @Test
    void perfilCorrectoEsValido() {
        try (ValidatorFactory fabrica = Validation.buildDefaultValidatorFactory()) {
            // Arrange
            PerfilRequest req = new PerfilRequest("cami_rojas", "avatar-2", List.of("Valorant"), true, false, true);

            // Act
            Set<ConstraintViolation<PerfilRequest>> errores = fabrica.getValidator().validate(req);

            // Assert
            assertThat(errores).isEmpty();
            assertThat(req.notifNuevosEventos()).isTrue();
        }
    }
}
