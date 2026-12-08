package com.duoc.pixelmeet.web.client;

import com.duoc.pixelmeet.web.client.ApiDtos.EventoResumen;
import com.duoc.pixelmeet.web.client.ApiDtos.Filtros;
import com.duoc.pixelmeet.web.client.ApiDtos.Foto;
import com.duoc.pixelmeet.web.client.ApiDtos.Home;
import com.duoc.pixelmeet.web.client.ApiDtos.Media;
import com.duoc.pixelmeet.web.client.ApiDtos.Valoracion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida la logica propia de los registros JSON intercambiados con la API. */
class ApiDtosTest {

    @Test
    void homeSinCompartidosUsaListaVacia() {
        // Arrange
        List<ApiDtos.Compartido> compartidos = null;

        // Act
        Home home = new Home(List.of(), List.of(), List.of(), compartidos);

        // Assert
        assertThat(home.compartidos()).isEmpty();
    }

    @Test
    void urlVideoSeArmaSegunLaPlataforma() {
        // Arrange
        Media youtube = new Media(1L, "VIDEO", "YOUTUBE", "abc123", "u", null);
        Media vimeo = new Media(2L, "VIDEO", "VIMEO", "987", "u", null);
        Media foto = new Media(3L, "FOTO", null, null, "u", null);

        // Act
        String urlYoutube = youtube.urlVideo();
        String urlVimeo = vimeo.urlVideo();
        String urlFoto = foto.urlVideo();

        // Assert
        assertThat(urlYoutube).isEqualTo("https://www.youtube.com/watch?v=abc123");
        assertThat(urlVimeo).isEqualTo("https://vimeo.com/987");
        assertThat(urlFoto).isNull();
    }

    @ParameterizedTest
    @CsvSource({"4.5, 5, 0", "3.2, 3, 2", "-1, 0, 5", "9, 5, 0"})
    void valoracionLimitaLasEstrellasEntreCeroYCinco(double promedio, int llenas, int vacias) {
        // Arrange
        Valoracion v = new Valoracion(promedio, 10, null);

        // Act
        int llenasCalculadas = v.llenas();
        int vaciasCalculadas = v.vacias();

        // Assert
        assertThat(llenasCalculadas).isEqualTo(llenas);
        assertThat(vaciasCalculadas).isEqualTo(vacias);
    }

    @Test
    void fotoComparaPorContenidoDelArreglo() {
        // Arrange
        Foto a = new Foto(new byte[]{1, 2}, "image/png");
        Foto b = new Foto(new byte[]{1, 2}, "image/png");
        Foto otroTipo = new Foto(new byte[]{1, 2}, "image/jpeg");
        Foto otrosBytes = new Foto(new byte[]{3}, "image/png");

        // Act
        boolean iguales = a.equals(b);

        // Assert
        assertThat(iguales).isTrue();
        assertThat(a).hasSameHashCodeAs(b);
        assertThat(a).isNotEqualTo(otroTipo).isNotEqualTo(otrosBytes);
        assertThat((Object) a).isNotEqualTo("no es foto");
    }

    @Test
    void fotoToStringNoMuestraLosBytes() {
        // Arrange
        Foto conDatos = new Foto(new byte[]{1, 2, 3}, "image/png");
        Foto sinDatos = new Foto(null, null);

        // Act
        String texto = conDatos.toString();

        // Assert
        assertThat(texto).isEqualTo("Foto[3 bytes, image/png]");
        assertThat(sinDatos).hasToString("Foto[0 bytes, null]");
    }

    @Test
    void filtrosVaciosIncluyenSoloLasModalidades() {
        // Arrange (sin datos previos)

        // Act
        Filtros f = Filtros.vacios();

        // Assert
        assertThat(f.videojuegos()).isEmpty();
        assertThat(f.modalidades()).containsExactly("PRESENCIAL", "ONLINE");
    }

    @Test
    void eventoResumenIndicaSiEsOnline() {
        // Arrange
        EventoResumen online = new EventoResumen(1L, "Copa", "Valorant", "Torneo", "ONLINE", "Chile", "Santiago",
                null, "r", "Gratis", 0, false, null);
        EventoResumen presencial = new EventoResumen(2L, "Copa", "Valorant", "Torneo", "PRESENCIAL", "Chile",
                "Santiago", null, "r", "Gratis", 0, false, null);

        // Act
        boolean esOnline = online.isOnline();

        // Assert
        assertThat(esOnline).isTrue();
        assertThat(presencial.isOnline()).isFalse();
    }

    @Test
    void solicitudesSimplesConservanSusDatos() {
        // Arrange
        ApiDtos.VideoRequest video = new ApiDtos.VideoRequest("https://youtu.be/x");
        ApiDtos.ComentarioRequest comentario = new ApiDtos.ComentarioRequest("Hola");
        ApiDtos.ValoracionRequest valoracion = new ApiDtos.ValoracionRequest(4);
        ApiDtos.CompartirRequest compartir = new ApiDtos.CompartirRequest("SITIO", "m");

        // Act
        String url = video.url();

        // Assert
        assertThat(url).isEqualTo("https://youtu.be/x");
        assertThat(comentario.texto()).isEqualTo("Hola");
        assertThat(valoracion.estrellas()).isEqualTo(4);
        assertThat(compartir.canal()).isEqualTo("SITIO");
    }

    @ParameterizedTest
    @CsvSource(value = {"EN_REVISION, true", "PUBLICADO, false", "RECHAZADO, false", "en_revision, false",
            "NULL, false"}, nullValues = "NULL")
    void comentarioIndicaSiEstaEnRevision(String estado, boolean esperado) {
        // Arrange
        ApiDtos.Comentario c = new ApiDtos.Comentario(1L, "camirojas", "avatar-1", "Hola", null, true, estado, false);

        // Act
        boolean enRevision = c.enRevision();

        // Assert
        assertThat(enRevision).isEqualTo(esperado);
        assertThat(c.estado()).isEqualTo(estado);
        assertThat(c.puedeReportar()).isFalse();
    }

    @Test
    void registrosDeModeracionConservanSusDatos() {
        // Arrange
        ApiDtos.ReporteRequest reporte = new ApiDtos.ReporteRequest("SPAM");
        ApiDtos.ReporteResultado resultado = new ApiDtos.ReporteResultado(3, true);
        ApiDtos.DecisionRequest decision = new ApiDtos.DecisionRequest(null);
        ApiDtos.ComentarioModeracion cm = new ApiDtos.ComentarioModeracion(7L, 1L, "Copa", "diegomz", "gamer2",
                "texto", null, "EN_REVISION", "Filtro automático", 2, List.of("SPAM"), null, null, null);
        ApiDtos.PanelModeracion panel = new ApiDtos.PanelModeracion("EN_REVISION",
                java.util.Map.of("EN_REVISION", 1L), List.of(cm));

        // Act
        String motivo = reporte.motivo();

        // Assert
        assertThat(motivo).isEqualTo("SPAM");
        assertThat(resultado.reportes()).isEqualTo(3);
        assertThat(resultado.enRevision()).isTrue();
        assertThat(decision.motivo()).isNull();
        assertThat(cm).isInstanceOf(java.io.Serializable.class);
        assertThat(cm.motivosReporte()).containsExactly("SPAM");
        assertThat(panel.totales()).containsEntry("EN_REVISION", 1L);
        assertThat(panel.comentarios()).containsExactly(cm);
    }
}
