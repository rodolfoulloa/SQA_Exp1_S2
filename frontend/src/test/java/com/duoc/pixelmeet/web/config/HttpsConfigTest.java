package com.duoc.pixelmeet.web.config;

import org.apache.catalina.connector.Connector;
import org.junit.jupiter.api.Test;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que con HTTPS activo se agregue un conector HTTP que redirige al puerto HTTPS. */
class HttpsConfigTest {

    @Test
    void agregaConectorHttpQueRedirigeAHttps() {
        // Arrange
        WebServerFactoryCustomizer<TomcatServletWebServerFactory> customizer =
                new HttpsConfig().conectorHttp(8080, 8443);
        TomcatServletWebServerFactory factory = new TomcatServletWebServerFactory();

        // Act
        customizer.customize(factory);

        // Assert
        assertThat(factory.getAdditionalConnectors()).hasSize(1);
        Connector http = factory.getAdditionalConnectors().get(0);
        assertThat(http.getScheme()).isEqualTo("http");
        assertThat(http.getPort()).isEqualTo(8080);
        assertThat(http.getSecure()).isFalse();
        assertThat(http.getRedirectPort()).isEqualTo(8443);
    }
}
