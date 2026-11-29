package com.duoc.pixelmeet.web.form;

import com.duoc.pixelmeet.web.client.ApiDtos.Perfil;
import com.duoc.pixelmeet.web.client.ApiDtos.PerfilRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida el formulario de perfil: carga desde la API, conversion y reglas de validacion. */
class PerfilFormTest {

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
    void desdeCopiaLosDatosDelPerfil() {
        // Arrange
        Perfil p = new Perfil("gamer1", "Camila", "camirojas", "avatar-2", List.of("Valorant"), true, false, true);

        // Act
        PerfilForm f = PerfilForm.desde(p);

        // Assert
        assertThat(f.getNombreUsuario()).isEqualTo("camirojas");
        assertThat(f.getAvatar()).isEqualTo("avatar-2");
        assertThat(f.getJuegos()).containsExactly("Valorant");
        assertThat(f.isNotifCorreo()).isTrue();
        assertThat(f.isNotifPush()).isFalse();
        assertThat(f.isNotifNuevosEventos()).isTrue();
    }

    @Test
    void aRequestConJuegosNulosEnviaListaVacia() {
        // Arrange
        PerfilForm f = new PerfilForm();
        f.setNombreUsuario("camirojas");
        f.setAvatar("avatar-1");
        f.setJuegos(null);
        f.setNotifPush(true);

        // Act
        PerfilRequest r = f.aRequest();

        // Assert
        assertThat(r.juegos()).isEmpty();
        assertThat(r.notifPush()).isTrue();
        assertThat(r.nombreUsuario()).isEqualTo("camirojas");
    }

    @Test
    void nombreDeUsuarioInvalidoYDemasiadosJuegosSonErrores() {
        // Arrange
        PerfilForm f = new PerfilForm();
        f.setNombreUsuario("con espacios!");
        f.setAvatar("");
        f.setJuegos(Collections.nCopies(13, "Valorant"));

        // Act
        Set<ConstraintViolation<PerfilForm>> errores = validador.validate(f);

        // Assert
        assertThat(errores).extracting(v -> v.getPropertyPath().toString())
                .contains("nombreUsuario", "avatar", "juegos");
    }

    @Test
    void perfilValidoNoTieneErrores() {
        // Arrange
        PerfilForm f = new PerfilForm();
        f.setNombreUsuario("cami_rojas");
        f.setAvatar("avatar-3");

        // Act
        Set<ConstraintViolation<PerfilForm>> errores = validador.validate(f);

        // Assert
        assertThat(errores).isEmpty();
    }
}
