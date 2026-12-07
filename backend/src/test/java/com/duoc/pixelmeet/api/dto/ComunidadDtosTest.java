package com.duoc.pixelmeet.api.dto;

import com.duoc.pixelmeet.api.dto.ComunidadDtos.ComentarioDto;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.ComentarioRequest;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.CompartidoDto;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.CompartirRequest;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.CompartirResultadoDto;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.EventoComunidadDto;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.MediaDto;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.ReporteRequest;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.ReporteResultadoDto;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.ValoracionDto;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.ValoracionRequest;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.VideoRequest;
import com.duoc.pixelmeet.api.model.CanalCompartir;
import com.duoc.pixelmeet.api.model.MotivoReporte;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida las reglas de las peticiones de comunidad y el contenido de sus respuestas. */
class ComunidadDtosTest {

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
    void videoSinEnlaceNoEsValido() {
        // Arrange
        VideoRequest req = new VideoRequest(" ");

        // Act
        Set<ConstraintViolation<VideoRequest>> errores = validador.validate(req);

        // Assert
        assertThat(errores).extracting(ConstraintViolation::getMessage).contains("El enlace es obligatorio");
    }

    @Test
    void comentarioDemasiadoLargoNoEsValido() {
        // Arrange
        ComentarioRequest req = new ComentarioRequest("a".repeat(501));

        // Act
        Set<ConstraintViolation<ComentarioRequest>> errores = validador.validate(req);

        // Assert
        assertThat(errores).extracting(ConstraintViolation::getMessage)
                .containsExactly("El comentario no puede superar 500 caracteres");
    }

    @Test
    void valoracionFueraDeRangoNoEsValida() {
        // Arrange
        ValoracionRequest cero = new ValoracionRequest(0);
        ValoracionRequest seis = new ValoracionRequest(6);
        ValoracionRequest tres = new ValoracionRequest(3);

        // Act
        Set<ConstraintViolation<ValoracionRequest>> erroresCero = validador.validate(cero);
        Set<ConstraintViolation<ValoracionRequest>> erroresSeis = validador.validate(seis);
        Set<ConstraintViolation<ValoracionRequest>> erroresTres = validador.validate(tres);

        // Assert
        assertThat(erroresCero).extracting(ConstraintViolation::getMessage)
                .containsExactly("La valoración mínima es 1 estrella");
        assertThat(erroresSeis).extracting(ConstraintViolation::getMessage)
                .containsExactly("La valoración máxima es 5 estrellas");
        assertThat(erroresTres).isEmpty();
    }

    @Test
    void compartirSinCanalNoEsValido() {
        // Arrange
        CompartirRequest sinCanal = new CompartirRequest(null, "hola");
        CompartirRequest valido = new CompartirRequest(CanalCompartir.SITIO, null);

        // Act
        Set<ConstraintViolation<CompartirRequest>> errores = validador.validate(sinCanal);

        // Assert
        assertThat(errores).extracting(ConstraintViolation::getMessage).containsExactly("Indica dónde compartir");
        assertThat(validador.validate(valido)).isEmpty();
        assertThat(valido.canal()).isEqualTo(CanalCompartir.SITIO);
    }

    @Test
    void lasRespuestasConservanSusDatos() {
        // Arrange
        LocalDateTime ahora = LocalDateTime.of(2026, 11, 1, 12, 0);
        MediaDto video = new MediaDto(1L, "VIDEO", "YOUTUBE", "dQw4w9WgXcQ", "camirojas", ahora);
        ComentarioDto comentario = new ComentarioDto(2L, "camirojas", "avatar-2", "Hola", ahora, true,
                "EN_REVISION", false);
        ValoracionDto valoracion = new ValoracionDto(4.5, 2, 5);
        CompartidoDto compartido = new CompartidoDto(3L, "Copa", "diegomz", "avatar-3", "Vamos", ahora);
        CompartirResultadoDto resultado = new CompartirResultadoDto(7);

        // Act
        EventoComunidadDto dto = new EventoComunidadDto(3L, true, List.of(), List.of(video), List.of(comentario),
                valoracion, 7);

        // Assert
        assertThat(dto.videos()).containsExactly(video);
        assertThat(dto.comentarios().getFirst().puedeEliminar()).isTrue();
        assertThat(dto.comentarios().getFirst().estado()).isEqualTo("EN_REVISION");
        assertThat(dto.comentarios().getFirst().puedeReportar()).isFalse();
        assertThat(dto.valoracion().miValoracion()).isEqualTo(5);
        assertThat(dto.puedeEditar()).isTrue();
        assertThat(compartido.evento()).isEqualTo("Copa");
        assertThat(resultado.vecesCompartido()).isEqualTo(dto.vecesCompartido());
    }

    @Test
    void reporteSinMotivoNoEsValido() {
        // Arrange
        ReporteRequest sinMotivo = new ReporteRequest(null);
        ReporteRequest valido = new ReporteRequest(MotivoReporte.SPAM);

        // Act
        Set<ConstraintViolation<ReporteRequest>> errores = validador.validate(sinMotivo);

        // Assert
        assertThat(errores).extracting(ConstraintViolation::getMessage).containsExactly("Indica el motivo del reporte");
        assertThat(validador.validate(valido)).isEmpty();
        assertThat(valido.motivo()).isEqualTo(MotivoReporte.SPAM);
    }

    @Test
    void elResultadoDelReporteIndicaSiQuedoEnRevision() {
        // Arrange / Act
        ReporteResultadoDto resultado = new ReporteResultadoDto(3, true);

        // Assert
        assertThat(resultado.reportes()).isEqualTo(3);
        assertThat(resultado.enRevision()).isTrue();
        assertThat(resultado).isEqualTo(new ReporteResultadoDto(3, true)).isNotEqualTo(new ReporteResultadoDto(2, false));
    }
}
