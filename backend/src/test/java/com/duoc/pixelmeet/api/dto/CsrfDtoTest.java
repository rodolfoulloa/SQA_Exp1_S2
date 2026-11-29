package com.duoc.pixelmeet.api.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que el DTO del token CSRF entregue el header y el valor recibidos. */
class CsrfDtoTest {

    @Test
    void entregaHeaderYToken() {
        // Arrange
        String header = "X-XSRF-TOKEN";

        // Act
        CsrfDto dto = new CsrfDto(header, "abc123");

        // Assert
        assertThat(dto.header()).isEqualTo("X-XSRF-TOKEN");
        assertThat(dto.token()).isEqualTo("abc123");
        assertThat(dto).isEqualTo(new CsrfDto("X-XSRF-TOKEN", "abc123"));
    }
}
