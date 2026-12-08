package com.duoc.pixelmeet.web.form;

import com.duoc.pixelmeet.web.client.ApiDtos.EventoRequest;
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

/** Valida las reglas de Bean Validation del formulario de publicacion y su conversion a la API. */
class EventoFormTest {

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

    private static EventoForm valido() {
        EventoForm f = new EventoForm();
        f.setNombre("Copa Andina");
        f.setVideojuego("Valorant");
        f.setTipo("Torneo");
        f.setModalidad("ONLINE");
        f.setPais("Chile");
        f.setCiudad("Santiago");
        f.setFechaHora(LocalDateTime.of(2027, 1, 15, 18, 30));
        f.setResumen("Resumen del torneo");
        f.setDescripcion("Descripción larga del torneo");
        f.setUbicacion("Movistar Arena");
        f.setEnlaceAcceso("https://twitch.tv/pixelmeet");
        f.setRequisitos("Equipos de 5");
        f.setInscripcion("En línea");
        f.setPrecio("Gratis");
        f.setCupos(32);
        return f;
    }

    @Test
    void formularioCompletoNoTieneErrores() {
        // Arrange
        EventoForm f = valido();

        // Act
        Set<ConstraintViolation<EventoForm>> errores = validador.validate(f);

        // Assert
        assertThat(errores).isEmpty();
    }

    /** Sin sesgo por teclado o idioma: apostrofo tipografico y acentos combinados son nombres de lugar validos. */
    @Test
    void ciudadYPaisAceptanApostrofoTipograficoYAcentosCombinados() {
        // Arrange
        EventoForm f = valido();
        f.setCiudad("O’Higgins");
        f.setPais("Perú");

        // Act
        Set<ConstraintViolation<EventoForm>> errores = validador.validate(f);

        // Assert
        assertThat(errores).isEmpty();
    }

    @Test
    void datosInvalidosGeneranErroresPorCampo() {
        // Arrange
        EventoForm f = valido();
        f.setNombre("ab");
        f.setModalidad("HIBRIDO");
        f.setCiudad("Santiago<script>");
        f.setEnlaceAcceso("http://inseguro.cl");
        f.setFechaHora(null);
        f.setCupos(0);

        // Act
        Set<ConstraintViolation<EventoForm>> errores = validador.validate(f);

        // Assert
        assertThat(errores).extracting(v -> v.getPropertyPath().toString())
                .contains("nombre", "modalidad", "ciudad", "enlaceAcceso", "fechaHora", "cupos");
    }

    @Test
    void aRequestCopiaTodosLosCampos() {
        // Arrange
        EventoForm f = valido();

        // Act
        EventoRequest r = f.aRequest();

        // Assert
        assertThat(r.nombre()).isEqualTo(f.getNombre());
        assertThat(r.videojuego()).isEqualTo(f.getVideojuego());
        assertThat(r.tipo()).isEqualTo(f.getTipo());
        assertThat(r.modalidad()).isEqualTo(f.getModalidad());
        assertThat(r.pais()).isEqualTo(f.getPais());
        assertThat(r.ciudad()).isEqualTo(f.getCiudad());
        assertThat(r.fechaHora()).isEqualTo(f.getFechaHora());
        assertThat(r.resumen()).isEqualTo(f.getResumen());
        assertThat(r.descripcion()).isEqualTo(f.getDescripcion());
        assertThat(r.ubicacion()).isEqualTo(f.getUbicacion());
        assertThat(r.enlaceAcceso()).isEqualTo(f.getEnlaceAcceso());
        assertThat(r.requisitos()).isEqualTo(f.getRequisitos());
        assertThat(r.inscripcion()).isEqualTo(f.getInscripcion());
        assertThat(r.precio()).isEqualTo(f.getPrecio());
        assertThat(r.cupos()).isEqualTo(32);
    }

    @Test
    void laModalidadPorDefectoEsPresencial() {
        // Arrange + Act
        EventoForm f = new EventoForm();

        // Assert
        assertThat(f.getModalidad()).isEqualTo("PRESENCIAL");
    }
}
