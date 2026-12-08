package com.duoc.pixelmeet.api.dto;

import com.duoc.pixelmeet.api.model.Modalidad;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida las reglas de Bean Validation de la peticion para publicar un evento. */
class EventoRequestTest {

    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void iniciar() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void cerrar() {
        fabrica.close();
    }

    private static EventoRequest peticion(String pais, String enlace, Integer cupos) {
        return new EventoRequest("Copa Andina", "Valorant", "Torneo", Modalidad.ONLINE, pais, "Santiago",
                LocalDateTime.of(2026, 12, 20, 18, 0), "Resumen del torneo", "Descripcion del torneo",
                null, enlace, "Ninguno", "Formulario", "Gratis", cupos);
    }

    @Test
    void peticionCompletaEsValida() {
        // Arrange
        EventoRequest req = peticion("Chile", "https://twitch.tv/copa", 64);

        // Act
        Set<ConstraintViolation<EventoRequest>> errores = validador.validate(req);

        // Assert
        assertThat(errores).isEmpty();
    }

    @Test
    void paisConNumerosEnlaceSinHttpsYCuposCeroNoSonValidos() {
        // Arrange
        EventoRequest req = peticion("Chile123", "http://twitch.tv/copa", 0);

        // Act
        Set<ConstraintViolation<EventoRequest>> errores = validador.validate(req);

        // Assert
        assertThat(errores).extracting(v -> v.getPropertyPath().toString())
                .containsExactlyInAnyOrder("pais", "enlaceAcceso", "cupos");
    }

    @Test
    void elPatronGeograficoAceptaTildesYGuiones() {
        // Arrange
        String ciudad = "Viña del Mar-Sur";

        // Act
        boolean valido = ciudad.matches(EventoRequest.TEXTO_GEO);

        // Assert
        assertThat(valido).isTrue();
        assertThat("Santiago<script>".matches(EventoRequest.TEXTO_GEO)).isFalse();
    }

    /** Sin sesgo por teclado o idioma: apostrofo tipografico y acentos combinados son nombres de lugar validos. */
    @Test
    void elPatronGeograficoAceptaApostrofoTipograficoYAcentosCombinados() {
        // Arrange
        String region = "Libertador General Bernardo O’Higgins";
        String ciudad = "Conceptión";

        // Act
        boolean regionValida = region.matches(EventoRequest.TEXTO_GEO);
        boolean ciudadValida = ciudad.matches(EventoRequest.TEXTO_GEO);

        // Assert
        assertThat(regionValida).isTrue();
        assertThat(ciudadValida).isTrue();
        assertThat("Santiago 123".matches(EventoRequest.TEXTO_GEO)).isFalse();
    }
}
