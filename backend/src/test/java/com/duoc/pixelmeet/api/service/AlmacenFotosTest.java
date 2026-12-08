package com.duoc.pixelmeet.api.service;

import com.duoc.pixelmeet.api.exception.RecursoNoEncontradoException;
import com.duoc.pixelmeet.api.exception.ValidacionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.image.RenderedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** Valida el guardado seguro de fotos: formato por firma, limites, recodificacion y nombres sin path traversal. */
class AlmacenFotosTest {

    @TempDir
    Path temporal;

    private AlmacenFotos almacen;

    @BeforeEach
    void preparar() {
        almacen = new AlmacenFotos(temporal.toString());
    }

    private static byte[] imagen(int ancho, int alto, int tipo, String formato) throws IOException {
        BufferedImage img = new BufferedImage(ancho, alto, tipo);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, formato, out);
        return out.toByteArray();
    }

    private static MockMultipartFile archivo(byte[] datos) {
        return new MockMultipartFile("archivo", "foto.bin", "application/octet-stream", datos);
    }

    private static void assertCampoArchivo(Throwable ex, String mensaje) {
        assertThat(ex).isInstanceOf(ValidacionException.class).hasMessage(mensaje);
        assertThat(((ValidacionException) ex).getCampo()).isEqualTo("archivo");
    }

    // ---------------- Guardar ----------------

    @Test
    void guardaUnPngValidoConNombreAleatorio() throws Exception {
        // Arrange
        MockMultipartFile png = archivo(imagen(20, 10, BufferedImage.TYPE_INT_ARGB, "png"));

        // Act
        AlmacenFotos.FotoGuardada guardada = almacen.guardar(png);

        // Assert
        assertThat(guardada.contentType()).isEqualTo("image/png");
        assertThat(guardada.archivo()).matches("^[0-9a-f-]{36}\\.png$");
        assertThat(temporal.resolve(guardada.archivo())).exists();
        BufferedImage leida = ImageIO.read(new ByteArrayInputStream(almacen.leer(guardada.archivo())));
        assertThat(leida.getWidth()).isEqualTo(20);
        assertThat(leida.getHeight()).isEqualTo(10);
    }

    @Test
    void guardaUnJpgValidoRecodificandoloEnRgb() throws Exception {
        // Arrange
        MockMultipartFile jpg = archivo(imagen(16, 16, BufferedImage.TYPE_INT_RGB, "jpg"));

        // Act
        AlmacenFotos.FotoGuardada guardada = almacen.guardar(jpg);

        // Assert
        assertThat(guardada.contentType()).isEqualTo("image/jpeg");
        assertThat(guardada.archivo()).endsWith(".jpg");
        byte[] guardados = almacen.leer(guardada.archivo());
        assertThat(guardados[0]).isEqualTo((byte) 0xFF);
        assertThat(guardados[1]).isEqualTo((byte) 0xD8);
    }

    @Test
    void archivoNuloOVacioLanzaValidacion() {
        // Arrange
        MockMultipartFile vacio = archivo(new byte[0]);

        // Act / Assert
        assertCampoArchivo(catchThrowable(() -> almacen.guardar(null)), "Selecciona una imagen");
        assertCampoArchivo(catchThrowable(() -> almacen.guardar(vacio)), "Selecciona una imagen");
    }

    @Test
    void archivoMayorA5MbLanzaValidacion() {
        // Arrange
        MultipartFile grande = mock(MultipartFile.class);
        when(grande.isEmpty()).thenReturn(false);
        when(grande.getSize()).thenReturn(AlmacenFotos.MAX_BYTES + 1);

        // Act
        Throwable ex = catchThrowable(() -> almacen.guardar(grande));

        // Assert
        assertCampoArchivo(ex, "La imagen no puede superar 5 MB");
    }

    @Test
    void errorAlLeerElArchivoLanzaValidacion() throws Exception {
        // Arrange
        MultipartFile ilegible = mock(MultipartFile.class);
        when(ilegible.isEmpty()).thenReturn(false);
        when(ilegible.getSize()).thenReturn(10L);
        when(ilegible.getBytes()).thenThrow(new IOException("disco"));

        // Act
        Throwable ex = catchThrowable(() -> almacen.guardar(ilegible));

        // Assert
        assertCampoArchivo(ex, "No se pudo leer la imagen");
    }

    @Test
    void formatoDistintoDeJpgOPngSeRechazaPorSuFirma() throws Exception {
        // Arrange
        MockMultipartFile gif = archivo(imagen(4, 4, BufferedImage.TYPE_INT_RGB, "gif"));
        MockMultipartFile corto = archivo(new byte[]{(byte) 0xFF});

        // Act / Assert
        assertCampoArchivo(catchThrowable(() -> almacen.guardar(gif)), "Solo se permiten imágenes JPG o PNG");
        assertCampoArchivo(catchThrowable(() -> almacen.guardar(corto)), "Solo se permiten imágenes JPG o PNG");
    }

    @Test
    void firmaJpgConContenidoDanadoSeRechaza() {
        // Arrange
        byte[] falso = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00, 0x01, 0x02, 0x03, 0x04};

        // Act
        Throwable ex = catchThrowable(() -> almacen.guardar(archivo(falso)));

        // Assert
        assertCampoArchivo(ex, "La imagen está dañada o no es válida");
    }

    @Test
    void imagenMayorA4000PixelesSeRechazaAntesDeDecodificar() throws Exception {
        // Arrange
        MockMultipartFile ancha = archivo(imagen(AlmacenFotos.MAX_LADO + 1, 1, BufferedImage.TYPE_BYTE_GRAY, "png"));

        // Act
        Throwable ex = catchThrowable(() -> almacen.guardar(ancha));

        // Assert
        assertCampoArchivo(ex, "La imagen no puede superar 4000 x 4000 píxeles");
    }

    @Test
    void imagenMasAltaQue4000PixelesTambienSeRechaza() throws Exception {
        // Arrange: el ancho es valido, solo el alto excede el limite.
        MockMultipartFile alta = archivo(imagen(1, AlmacenFotos.MAX_LADO + 1, BufferedImage.TYPE_BYTE_GRAY, "png"));

        // Act
        Throwable ex = catchThrowable(() -> almacen.guardar(alta));

        // Assert
        assertCampoArchivo(ex, "La imagen no puede superar 4000 x 4000 píxeles");
        assertThat(archivosGuardados()).isEmpty();
    }

    @Test
    void jpgEnEscalaDeGrisesSeConvierteARgbAlRecodificar() throws Exception {
        // Arrange: un JPG en grises se decodifica como TYPE_BYTE_GRAY, distinto de RGB.
        MockMultipartFile gris = archivo(imagen(8, 6, BufferedImage.TYPE_BYTE_GRAY, "jpg"));

        // Act
        AlmacenFotos.FotoGuardada guardada = almacen.guardar(gris);

        // Assert
        assertThat(guardada.contentType()).isEqualTo("image/jpeg");
        BufferedImage leida = ImageIO.read(new ByteArrayInputStream(almacen.leer(guardada.archivo())));
        assertThat(leida.getWidth()).isEqualTo(8);
        assertThat(leida.getHeight()).isEqualTo(6);
        assertThat(leida.getColorModel().getNumComponents()).isEqualTo(3);
    }

    @Test
    void siNoHayEscritorParaRecodificarSeRechazaSinGuardarNada() throws Exception {
        // Arrange: ImageIO real salvo write, que informa que no pudo codificar la imagen.
        MockMultipartFile png = archivo(imagen(5, 5, BufferedImage.TYPE_INT_ARGB, "png"));
        Throwable ex;
        try (MockedStatic<ImageIO> io = mockStatic(ImageIO.class, CALLS_REAL_METHODS)) {
            io.when(() -> ImageIO.write(any(RenderedImage.class), anyString(), any(OutputStream.class)))
                    .thenReturn(false);

            // Act
            ex = catchThrowable(() -> almacen.guardar(png));
        }

        // Assert
        assertCampoArchivo(ex, "La imagen está dañada o no es válida");
        assertThat(archivosGuardados()).isEmpty();
    }

    @Test
    void errorDeEscrituraAlRecodificarSeRechazaSinGuardarNada() throws Exception {
        // Arrange: ImageIO real salvo write, que falla con un error de E/S durante la recodificacion.
        MockMultipartFile jpg = archivo(imagen(5, 5, BufferedImage.TYPE_INT_RGB, "jpg"));
        Throwable ex;
        try (MockedStatic<ImageIO> io = mockStatic(ImageIO.class, CALLS_REAL_METHODS)) {
            io.when(() -> ImageIO.write(any(RenderedImage.class), anyString(), any(OutputStream.class)))
                    .thenThrow(new IOException("codificador"));

            // Act
            ex = catchThrowable(() -> almacen.guardar(jpg));
        }

        // Assert
        assertCampoArchivo(ex, "La imagen está dañada o no es válida");
        assertThat(archivosGuardados()).isEmpty();
    }

    @Test
    void siElDirectorioDesaparecioNoSePuedeGuardar() throws Exception {
        // Arrange
        Path sub = temporal.resolve("sub");
        AlmacenFotos otro = new AlmacenFotos(sub.toString());
        Files.delete(sub);
        MockMultipartFile png = archivo(imagen(2, 2, BufferedImage.TYPE_INT_ARGB, "png"));

        // Act / Assert
        assertThatThrownBy(() -> otro.guardar(png))
                .isInstanceOf(UncheckedIOException.class)
                .hasMessage("No se pudo guardar la imagen");
    }

    @Test
    void siNoSePuedeCrearElDirectorioLanzaExcepcion() throws Exception {
        // Arrange
        Path archivoNormal = Files.writeString(temporal.resolve("no-es-directorio.txt"), "x");

        // Act / Assert
        assertThatThrownBy(() -> new AlmacenFotos(archivoNormal.toString()))
                .isInstanceOf(UncheckedIOException.class)
                .hasMessage("No se pudo crear el directorio de fotos");
    }

    // ---------------- Leer y eliminar ----------------

    @Test
    void leerRechazaNombresNoGeneradosPorElServidor() {
        // Arrange
        String[] nombres = {null, "../secreto.png", "foto.png", "0F8FAD5B-D9CB-469F-A165-70867728950E.png"};

        // Act / Assert
        for (String nombre : nombres) {
            assertThatThrownBy(() -> almacen.leer(nombre))
                    .isInstanceOf(RecursoNoEncontradoException.class)
                    .hasMessage("Imagen no encontrada");
        }
    }

    @Test
    void leerUnArchivoInexistenteLanzaNoEncontrado() {
        // Arrange
        String nombre = "0f8fad5b-d9cb-469f-a165-70867728950e.jpg";

        // Act / Assert
        assertThatThrownBy(() -> almacen.leer(nombre)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void eliminarBorraElArchivoYNoFallaSiNoExiste() throws Exception {
        // Arrange
        AlmacenFotos.FotoGuardada guardada = almacen.guardar(archivo(imagen(3, 3, BufferedImage.TYPE_INT_ARGB, "png")));

        // Act
        almacen.eliminar(guardada.archivo());
        almacen.eliminar(guardada.archivo());

        // Assert
        assertThat(temporal.resolve(guardada.archivo())).doesNotExist();
    }

    @Test
    void eliminarUnaRutaQueNoSePuedeBorrarLanzaExcepcion() throws Exception {
        // Arrange: un directorio con contenido y nombre valido no se puede borrar
        String nombre = "0f8fad5b-d9cb-469f-a165-70867728950e.png";
        Path directorio = Files.createDirectory(temporal.resolve(nombre));
        Files.writeString(directorio.resolve("dentro.txt"), "x");

        // Act / Assert
        assertThatThrownBy(() -> almacen.eliminar(nombre))
                .isInstanceOf(UncheckedIOException.class)
                .hasMessage("No se pudo eliminar la imagen");
    }

    private List<Path> archivosGuardados() throws IOException {
        try (Stream<Path> archivos = Files.list(temporal)) {
            return archivos.toList();
        }
    }

    private static Throwable catchThrowable(org.assertj.core.api.ThrowableAssert.ThrowingCallable accion) {
        return org.assertj.core.api.Assertions.catchThrowable(accion);
    }
}
