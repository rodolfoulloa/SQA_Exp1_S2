package com.duoc.pixelmeet.api.dto;

import com.duoc.pixelmeet.api.dto.ModeracionDtos.ComentarioModeracionDto;
import com.duoc.pixelmeet.api.dto.ModeracionDtos.DecisionRequest;
import com.duoc.pixelmeet.api.dto.ModeracionDtos.PanelModeracionDto;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida el motivo de las decisiones de moderacion y el contenido del panel de moderacion. */
class ModeracionDtosTest {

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

    @Test
    void elMotivoDeLaDecisionEsOpcionalPeroNoSuperaLos200Caracteres() {
        // Arrange
        DecisionRequest largo = new DecisionRequest("a".repeat(201));
        DecisionRequest limite = new DecisionRequest("a".repeat(200));
        DecisionRequest sinMotivo = new DecisionRequest(null);

        // Act
        Set<ConstraintViolation<DecisionRequest>> errores = validador.validate(largo);

        // Assert
        assertThat(errores).extracting(ConstraintViolation::getMessage)
                .containsExactly("El motivo no puede superar 200 caracteres");
        assertThat(validador.validate(limite)).isEmpty();
        assertThat(validador.validate(sinMotivo)).isEmpty();
        assertThat(sinMotivo.motivo()).isNull();
    }

    @Test
    void elPanelConservaElEstadoLosTotalesYLosComentarios() {
        // Arrange
        LocalDateTime ahora = LocalDateTime.of(2026, 11, 1, 12, 0);
        ComentarioModeracionDto comentario = new ComentarioModeracionDto(5L, 1L, "Copa", "camirojas", "gamer1",
                "Texto", ahora, "RECHAZADO", "Reportado por 3 usuarios", 3,
                List.of("Spam o publicidad"), "admin", ahora.plusHours(1), "Spam");

        // Act
        PanelModeracionDto panel = new PanelModeracionDto("RECHAZADO",
                Map.of("PUBLICADO", 10L, "EN_REVISION", 0L, "RECHAZADO", 1L), List.of(comentario));

        // Assert
        assertThat(panel.estado()).isEqualTo("RECHAZADO");
        assertThat(panel.totales()).containsEntry("RECHAZADO", 1L);
        assertThat(panel.comentarios()).containsExactly(comentario);
        assertThat(comentario.reportes()).isEqualTo(3);
        assertThat(comentario.motivosReporte()).containsExactly("Spam o publicidad");
        assertThat(comentario.moderadoPor()).isEqualTo("admin");
        assertThat(comentario.moderadoEn()).isEqualTo(ahora.plusHours(1));
        assertThat(comentario.motivoModeracion()).isEqualTo("Spam");
        assertThat(comentario.autorCuenta()).isEqualTo("gamer1");
        assertThat(comentario.evento()).isEqualTo("Copa");
    }

    @Test
    void laClaseContenedoraNoSePuedeInstanciar() throws Exception {
        // Arrange
        Constructor<ModeracionDtos> constructor = ModeracionDtos.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        // Act
        ModeracionDtos instancia = constructor.newInstance();

        // Assert
        assertThat(Modifier.isPrivate(constructor.getModifiers())).isTrue();
        assertThat(instancia).isNotNull();
    }
}
