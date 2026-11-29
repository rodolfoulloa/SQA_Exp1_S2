package com.duoc.pixelmeet.web.client;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Valida que ApiException conserve el tipo, el mensaje y los campos con error. */
class ApiExceptionTest {

    @Test
    void conservaTipoMensajeYCamposComoCopiaInmutable() {
        // Arrange
        Map<String, String> campos = new HashMap<>(Map.of("correo", "Duplicado"));

        // Act
        ApiException ex = new ApiException(ApiException.Tipo.VALIDACION, "Datos inválidos", campos);
        campos.put("nombre", "agregado despues");

        // Assert
        assertThat(ex.getTipo()).isEqualTo(ApiException.Tipo.VALIDACION);
        assertThat(ex.getMessage()).isEqualTo("Datos inválidos");
        assertThat(ex.getCampos()).containsOnlyKeys("correo");
        assertThatThrownBy(() -> ex.getCampos().put("x", "y")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void camposNulosQuedanComoMapaVacio() {
        // Arrange
        Map<String, String> campos = null;

        // Act
        ApiException ex = new ApiException(ApiException.Tipo.NO_ENCONTRADO, "No existe", campos);

        // Assert
        assertThat(ex.getCampos()).isEmpty();
    }

    @Test
    void conCausaGuardaLaExcepcionOriginal() {
        // Arrange
        IllegalStateException causa = new IllegalStateException("conexion rechazada");

        // Act
        ApiException ex = new ApiException(ApiException.Tipo.NO_DISPONIBLE, "No disponible", causa);

        // Assert
        assertThat(ex.getCause()).isSameAs(causa);
        assertThat(ex.getTipo()).isEqualTo(ApiException.Tipo.NO_DISPONIBLE);
        assertThat(ex.getCampos()).isEmpty();
    }
}
