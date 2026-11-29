package com.duoc.pixelmeet.api;

import com.duoc.pixelmeet.api.controller.AdminController;
import com.duoc.pixelmeet.api.security.JwtService;
import com.duoc.pixelmeet.api.service.AdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.security.web.SecurityFilterChain;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prueba global de Spring Boot: valida que el contexto completo de la API se levante.
 * Reutiliza la configuracion de {@link ApiTestBase} para compartir el mismo contexto con las demas pruebas.
 */
class PixelMeetApiApplicationTests extends ApiTestBase {

    @Autowired
    private ApplicationContext contexto;

    @Test
    void contextLoads() {
        // Arrange
        Class<?>[] componentes = {AdminController.class, AdminService.class, JwtService.class,
                SecurityFilterChain.class};

        // Act
        boolean todosPresentes = java.util.Arrays.stream(componentes)
                .allMatch(c -> contexto.getBeanNamesForType(c).length > 0);

        // Assert
        assertThat(contexto).isNotNull();
        assertThat(todosPresentes).isTrue();
        assertThat(mvc).isNotNull();
    }
}
