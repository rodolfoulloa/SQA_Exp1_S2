package com.duoc.pixelmeet.api.controller;

import com.duoc.pixelmeet.api.dto.ComunidadDtos.ComentarioDto;
import com.duoc.pixelmeet.api.dto.ComunidadDtos.ComentarioRequest;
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
import com.duoc.pixelmeet.api.service.ComunidadService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Valida que el controlador de comunidad delegue en el servicio usando el usuario del token. */
@ExtendWith(MockitoExtension.class)
class ComunidadControllerTest {

    @Mock
    private ComunidadService comunidad;

    @InjectMocks
    private ComunidadController controller;

    private final Authentication auth = new TestingAuthenticationToken("gamer1", null);
    private final LocalDateTime ahora = LocalDateTime.of(2026, 11, 1, 12, 0);

    @Test
    void verDevuelveLaComunidadDelEvento() {
        // Arrange
        EventoComunidadDto dto = new EventoComunidadDto(1L, false, List.of(), List.of(), List.of(),
                new ValoracionDto(0, 0, null), 0);
        when(comunidad.comunidad(1L, "gamer1")).thenReturn(dto);

        // Act
        EventoComunidadDto res = controller.ver(1L, auth);

        // Assert
        assertThat(res).isSameAs(dto);
    }

    @Test
    void subirFotoYAgregarVideoDelegaEnElServicio() {
        // Arrange
        MockMultipartFile archivo = new MockMultipartFile("archivo", "f.png", "image/png", new byte[]{1});
        MediaDto foto = new MediaDto(5L, "FOTO", null, null, "camirojas", ahora);
        MediaDto video = new MediaDto(6L, "VIDEO", "VIMEO", "76979871", "camirojas", ahora);
        when(comunidad.agregarFoto(1L, "gamer1", archivo)).thenReturn(foto);
        when(comunidad.agregarVideo(1L, "gamer1", "https://vimeo.com/76979871")).thenReturn(video);

        // Act
        MediaDto r1 = controller.subirFoto(1L, archivo, auth);
        MediaDto r2 = controller.agregarVideo(1L, new VideoRequest("https://vimeo.com/76979871"), auth);

        // Assert
        assertThat(r1).isSameAs(foto);
        assertThat(r2).isSameAs(video);
    }

    @Test
    void eliminarMediaYComentarioDelegaEnElServicio() {
        // Arrange
        Long eventoId = 1L;

        // Act
        controller.eliminarMedia(eventoId, 5L, auth);
        controller.eliminarComentario(eventoId, 7L, auth);

        // Assert
        verify(comunidad).eliminarMedia(1L, 5L, "gamer1");
        verify(comunidad).eliminarComentario(1L, 7L, "gamer1");
    }

    @Test
    void fotoPngSeEntregaConTipoNombreYCachePrivada() {
        // Arrange
        byte[] datos = {1, 2, 3};
        when(comunidad.foto(1L, 5L)).thenReturn(new ComunidadService.ContenidoFoto(datos, "image/png"));

        // Act
        ResponseEntity<byte[]> res = controller.foto(1L, 5L);

        // Assert
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(res.getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_PNG);
        assertThat(res.getHeaders().getCacheControl()).contains("private");
        assertThat(res.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)).contains("foto-5.png");
        assertThat(res.getBody()).containsExactly(1, 2, 3);
    }

    @Test
    void fotoJpgSeEntregaConExtensionJpg() {
        // Arrange
        when(comunidad.foto(1L, 6L)).thenReturn(new ComunidadService.ContenidoFoto(new byte[]{9}, "image/jpeg"));

        // Act
        ResponseEntity<byte[]> res = controller.foto(1L, 6L);

        // Assert
        assertThat(res.getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_JPEG);
        assertThat(res.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)).contains("foto-6.jpg");
    }

    @Test
    void comentarValorarYCompartirDelegaEnElServicio() {
        // Arrange
        ComentarioDto comentario = new ComentarioDto(7L, "camirojas", "avatar-2", "Hola", ahora, true,
                "PUBLICADO", false);
        ValoracionDto valoracion = new ValoracionDto(4.0, 1, 4);
        CompartirRequest compartir = new CompartirRequest(CanalCompartir.SITIO, "Vamos");
        when(comunidad.comentar(1L, "gamer1", "Hola")).thenReturn(comentario);
        when(comunidad.valorar(1L, "gamer1", 4)).thenReturn(valoracion);
        when(comunidad.compartir(1L, "gamer1", compartir)).thenReturn(new CompartirResultadoDto(3));

        // Act
        ComentarioDto r1 = controller.comentar(1L, new ComentarioRequest("Hola"), auth);
        ValoracionDto r2 = controller.valorar(1L, new ValoracionRequest(4), auth);
        CompartirResultadoDto r3 = controller.compartir(1L, compartir, auth);

        // Assert
        assertThat(r1).isSameAs(comentario);
        assertThat(r2).isSameAs(valoracion);
        assertThat(r3.vecesCompartido()).isEqualTo(3);
    }

    @Test
    void reportarComentarioDelegaEnElServicioConElMotivo() {
        // Arrange
        ReporteResultadoDto resultado = new ReporteResultadoDto(3, true);
        when(comunidad.reportarComentario(1L, 7L, "gamer1", MotivoReporte.ILEGAL)).thenReturn(resultado);

        // Act
        ReporteResultadoDto res = controller.reportarComentario(1L, 7L, new ReporteRequest(MotivoReporte.ILEGAL), auth);

        // Assert
        assertThat(res).isSameAs(resultado);
    }
}
