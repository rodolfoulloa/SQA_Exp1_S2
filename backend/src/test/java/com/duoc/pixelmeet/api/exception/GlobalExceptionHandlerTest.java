package com.duoc.pixelmeet.api.exception;

import com.duoc.pixelmeet.api.dto.ErrorDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** Valida que cada excepcion se traduzca al codigo HTTP y al JSON de error esperados. */
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest req;

    @BeforeEach
    void preparar() {
        handler = new GlobalExceptionHandler();
        req = new MockHttpServletRequest("POST", "/api/prueba");
    }

    /** Objeto con dos campos, usado para armar errores de validacion. */
    static class Formulario {
        private String nombre;
        private String correo;

        public String getNombre() { return nombre; }
        public String getCorreo() { return correo; }
    }

    @Test
    void validacionDevuelve400ConElPrimerMensajeDeCadaCampo() throws Exception {
        // Arrange
        BeanPropertyBindingResult errores = new BeanPropertyBindingResult(new Formulario(), "formulario");
        errores.rejectValue("nombre", "NotBlank", "El nombre es obligatorio");
        errores.rejectValue("nombre", "Size", "Otro mensaje del nombre");
        errores.rejectValue("correo", "Email", "Ingresa un correo válido");
        MethodParameter parametro = new MethodParameter(Object.class.getMethod("equals", Object.class), 0);
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parametro, errores);

        // Act
        ResponseEntity<ErrorDto> res = handler.validacion(ex, req);

        // Assert
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(res.getBody().ruta()).isEqualTo("/api/prueba");
        assertThat(res.getBody().campos()).containsExactly(
                org.assertj.core.api.Assertions.entry("nombre", "El nombre es obligatorio"),
                org.assertj.core.api.Assertions.entry("correo", "Ingresa un correo válido"));
    }

    @Test
    void solicitudInvalidaDevuelve400() {
        // Arrange
        IllegalArgumentException ex = new IllegalArgumentException("fecha invalida");

        // Act
        ResponseEntity<ErrorDto> res = handler.solicitudInvalida(ex, req);

        // Assert
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(res.getBody().mensaje()).isEqualTo("Solicitud inválida");
        assertThat(res.getBody().error()).isEqualTo("Bad Request");
    }

    @Test
    void credencialesInvalidasODeshabilitadasDevuelven401ConElMismoMensaje() {
        // Arrange
        BadCredentialsException malas = new BadCredentialsException("clave");
        DisabledException deshabilitada = new DisabledException("inactivo");

        // Act
        ResponseEntity<ErrorDto> r1 = handler.credenciales(malas, req);
        ResponseEntity<ErrorDto> r2 = handler.credenciales(deshabilitada, req);

        // Assert
        assertThat(r1.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(r2.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(r1.getBody().mensaje()).isEqualTo(r2.getBody().mensaje())
                .isEqualTo("Usuario o contraseña incorrectos");
    }

    @Test
    void accesoDenegadoDevuelve403() {
        // Arrange
        AccessDeniedException ex = new AccessDeniedException("no");

        // Act
        ResponseEntity<ErrorDto> res = handler.accesoDenegado(ex, req);

        // Assert
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(res.getBody().mensaje()).isEqualTo("No tienes permisos para este recurso");
    }

    @Test
    void demasiadosIntentosDevuelve429ConElMensajeDeLaExcepcion() {
        // Arrange
        DemasiadosIntentosException ex = new DemasiadosIntentosException("Espera unos minutos");

        // Act
        ResponseEntity<ErrorDto> res = handler.demasiadosIntentos(ex, req);

        // Assert
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(res.getBody().mensaje()).isEqualTo("Espera unos minutos");
    }

    @Test
    void recursoNoEncontradoYRutaInexistenteDevuelven404() {
        // Arrange
        RecursoNoEncontradoException noEncontrado = new RecursoNoEncontradoException("Evento no encontrado");
        NoResourceFoundException rutaInexistente = mock(NoResourceFoundException.class);

        // Act
        ResponseEntity<ErrorDto> r1 = handler.noEncontrado(noEncontrado, req);
        ResponseEntity<ErrorDto> r2 = handler.rutaNoExiste(rutaInexistente, req);

        // Assert
        assertThat(r1.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(r1.getBody().mensaje()).isEqualTo("Evento no encontrado");
        assertThat(r2.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(r2.getBody().mensaje()).isEqualTo("Recurso no encontrado");
    }

    @Test
    void conflictoDevuelve409ConElCampo() {
        // Arrange
        ConflictoException ex = new ConflictoException("correo", "El correo ya está registrado");

        // Act
        ResponseEntity<ErrorDto> res = handler.conflicto(ex, req);

        // Assert
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(res.getBody().campos()).containsEntry("correo", "El correo ya está registrado");
    }

    @Test
    void reglaDeNegocioDevuelve400ConElCampo() {
        // Arrange
        ValidacionException ex = new ValidacionException("fechaHora", "La fecha debe ser futura");

        // Act
        ResponseEntity<ErrorDto> res = handler.reglaNegocio(ex, req);

        // Assert
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(res.getBody().campos()).containsEntry("fechaHora", "La fecha debe ser futura");
    }

    @Test
    void archivoGrandeDevuelve400SobreElCampoArchivo() {
        // Arrange
        MaxUploadSizeExceededException ex = new MaxUploadSizeExceededException(5L * 1024 * 1024);

        // Act
        ResponseEntity<ErrorDto> res = handler.archivoGrande(ex, req);

        // Assert
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(res.getBody().campos()).containsEntry("archivo", "La imagen no puede superar 5 MB");
    }

    @Test
    void multipartInvalidoOSinArchivoDevuelve400() {
        // Arrange
        MultipartException multipart = new MultipartException("no es multipart");
        MissingServletRequestPartException sinParte = new MissingServletRequestPartException("archivo");

        // Act
        ResponseEntity<ErrorDto> r1 = handler.multipartInvalido(multipart, req);
        ResponseEntity<ErrorDto> r2 = handler.multipartInvalido(sinParte, req);

        // Assert
        assertThat(r1.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(r1.getBody().campos()).containsEntry("archivo", "Selecciona una imagen");
        assertThat(r2.getBody().campos()).containsEntry("archivo", "Selecciona una imagen");
    }

    @Test
    void errorInesperadoDevuelve500SinDetallesInternos() {
        // Arrange
        IllegalStateException ex = new IllegalStateException("detalle interno de la base de datos");

        // Act
        ResponseEntity<ErrorDto> res = handler.inesperado(ex, req);

        // Assert
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(res.getBody().mensaje()).isEqualTo("Ocurrió un error inesperado");
        assertThat(res.getBody().toString()).doesNotContain("base de datos");
    }
}
