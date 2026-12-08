package com.duoc.pixelmeet.web;

import com.duoc.pixelmeet.web.client.PixelMeetApiClient;
import com.duoc.pixelmeet.web.controller.HomeController;
import com.duoc.pixelmeet.web.security.ApiAuthenticationProvider;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.boot.SpringApplication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;

/** Prueba global de Spring Boot: el contexto completo de la aplicacion web se levanta sin errores. */
@SpringBootTest
@AutoConfigureMockMvc
class PixelMeetWebApplicationTests {

    @Autowired
    private ApplicationContext contexto;

    @MockitoBean
    private PixelMeetApiClient api;

    @Test
    void contextLoads() {
        // Arrange + Act (Spring levanta el contexto antes de la prueba)

        // Assert
        assertThat(contexto).isNotNull();
        assertThat(contexto.getBean(PixelMeetWebApplication.class)).isNotNull();
        assertThat(contexto.getBean(HomeController.class)).isNotNull();
        assertThat(contexto.getBean(ApiAuthenticationProvider.class)).isNotNull();
        assertThat(contexto.getBean(SecurityFilterChain.class)).isNotNull();
    }

    @Test
    void mainDelegaEnSpringApplicationConLosArgumentos() {
        // Arrange
        String[] args = {"--server.port=0"};
        try (MockedStatic<SpringApplication> spring = Mockito.mockStatic(SpringApplication.class)) {

            // Act
            PixelMeetWebApplication.main(args);

            // Assert
            spring.verify(() -> SpringApplication.run(PixelMeetWebApplication.class, args));
            spring.verifyNoMoreInteractions();
        }
    }
}
