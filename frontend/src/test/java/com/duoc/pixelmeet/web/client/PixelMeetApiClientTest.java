package com.duoc.pixelmeet.web.client;

import com.duoc.pixelmeet.web.config.ApiProperties;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Prueba el cliente contra un servidor HTTP local que simula la API. */
class PixelMeetApiClientTest {

    private static final String JWT = "jwt-123";
    private static final String USUARIO_JSON = "{\"id\":2,\"username\":\"gamer1\",\"email\":\"g@pixelmeet.cl\","
            + "\"nombre\":\"Camila\",\"activo\":true,\"roles\":[\"USER\"]}";
    private static final String PERFIL_JSON = "{\"cuenta\":\"gamer1\",\"nombre\":\"Camila\",\"nombreUsuario\":"
            + "\"camirojas\",\"avatar\":\"avatar-2\",\"juegos\":[\"Valorant\"],\"notifCorreo\":true,"
            + "\"notifPush\":false,\"notifNuevosEventos\":true}";

    private HttpServer server;
    private PixelMeetApiClient client;
    private final AtomicReference<String> ultimaQuery = new AtomicReference<>();
    private final AtomicReference<String> ultimoAuth = new AtomicReference<>();
    private final AtomicReference<String> ultimoCuerpo = new AtomicReference<>();
    private final AtomicReference<String> ultimoCsrf = new AtomicReference<>();
    private final AtomicReference<String> ultimoMetodo = new AtomicReference<>();
    private final AtomicReference<String> ultimaRuta = new AtomicReference<>();
    private final AtomicReference<String> modoCsrf = new AtomicReference<>("ok");
    /** Respuestas programadas por ruta exacta: estado, content-type (puede ser null) y cuerpo. */
    private final Map<String, Respuesta> respuestas = new ConcurrentHashMap<>();

    private record Respuesta(int estado, String contentType, byte[] cuerpo) {
        static Respuesta json(int estado, String cuerpo) {
            return new Respuesta(estado, "application/json", cuerpo.getBytes(StandardCharsets.UTF_8));
        }
    }

    @BeforeEach
    void iniciar() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/eventos", ex -> {
            ultimaQuery.set(ex.getRequestURI().getRawQuery());
            ultimoAuth.set(ex.getRequestHeaders().getFirst("Authorization"));
            String path = ex.getRequestURI().getPath();
            if ("POST".equals(ex.getRequestMethod())) {
                ultimoCsrf.set(ex.getRequestHeaders().getFirst("X-XSRF-TOKEN") + "|"
                        + ex.getRequestHeaders().getFirst("Cookie"));
                ultimoCuerpo.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                responder(ex, 201, "{\"id\":9,\"nombre\":\"Torneo\",\"modalidad\":\"ONLINE\",\"fechaHora\":"
                        + "\"2027-01-15T18:30:00\",\"fotos\":[],\"interesados\":0,\"destacado\":false}");
            } else if (path.equals("/api/eventos/1") && ultimoAuth.get() == null) {
                responder(ex, 401, "{\"estado\":401,\"mensaje\":\"Debes iniciar sesión\"}");
            } else if (path.equals("/api/eventos/1")) {
                responder(ex, 200, "{\"id\":1,\"nombre\":\"Copa\",\"modalidad\":\"ONLINE\",\"fechaHora\":"
                        + "\"2026-11-21T10:00:00\",\"fotos\":[\"a.svg\"],\"interesados\":5,\"destacado\":false}");
            } else if (path.equals("/api/eventos/2")) {
                responder(ex, 404, "{\"estado\":404,\"mensaje\":\"Evento no encontrado\"}");
            } else {
                responder(ex, 200, "[]");
            }
        });
        server.createContext("/api/auth/csrf", ex -> {
            switch (modoCsrf.get()) {
                case "sinCookie" -> responder(ex, 200, "{\"header\":\"X-XSRF-TOKEN\",\"token\":\"tok-123\"}");
                case "sinCuerpo" -> {
                    ex.getResponseHeaders().add("Set-Cookie", "XSRF-TOKEN=tok-123; Path=/");
                    ex.sendResponseHeaders(200, -1);
                    ex.close();
                }
                default -> {
                    ex.getResponseHeaders().add("Set-Cookie", "OTRA=1; Path=/");
                    ex.getResponseHeaders().add("Set-Cookie",
                            "XSRF-TOKEN=tok-123; Path=/; Secure; HttpOnly; SameSite=Strict");
                    responder(ex, 200, "{\"header\":\"X-XSRF-TOKEN\",\"token\":\"tok-123\"}");
                }
            }
        });
        // Rutas con respuestas programables por cada prueba.
        for (String contexto : List.of("/api/auth/registro", "/api/auth/login", "/api/home", "/api/eventos/filtros",
                "/api/eventos/5", "/api/perfil", "/api/admin")) {
            server.createContext(contexto, this::programada);
        }
        respuestas.put("/api/auth/registro", Respuesta.json(409,
                "{\"estado\":409,\"mensaje\":\"El correo ya está registrado\","
                        + "\"campos\":{\"correo\":\"El correo ya está registrado\"}}"));
        respuestas.put("/api/auth/login", Respuesta.json(429, "{\"estado\":429,\"mensaje\":\"Demasiados intentos\"}"));
        server.start();
        client = new PixelMeetApiClient(new ApiProperties(
                "http://127.0.0.1:" + server.getAddress().getPort(), 1000, 2000));
    }

    @AfterEach
    void detener() {
        server.stop(0);
    }

    private void programada(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        ultimoMetodo.set(ex.getRequestMethod());
        ultimaRuta.set(path);
        ultimaQuery.set(ex.getRequestURI().getRawQuery());
        ultimoAuth.set(ex.getRequestHeaders().getFirst("Authorization"));
        ultimoCsrf.set(ex.getRequestHeaders().getFirst("X-XSRF-TOKEN") + "|"
                + ex.getRequestHeaders().getFirst("Cookie"));
        ultimoCuerpo.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        Respuesta r = respuestas.getOrDefault(path, Respuesta.json(404, "{\"estado\":404,\"mensaje\":\"No existe\"}"));
        if (r.contentType() != null) {
            ex.getResponseHeaders().add("Content-Type", r.contentType());
        }
        if (r.cuerpo().length == 0) {
            ex.sendResponseHeaders(r.estado(), -1);
        } else {
            ex.sendResponseHeaders(r.estado(), r.cuerpo().length);
            ex.getResponseBody().write(r.cuerpo());
        }
        ex.close();
    }

    private static void responder(HttpExchange ex, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }

    private void programar(String ruta, int estado, String cuerpo) {
        respuestas.put(ruta, Respuesta.json(estado, cuerpo));
    }

    private void programarVacio(String ruta) {
        respuestas.put(ruta, new Respuesta(204, null, new byte[0]));
    }

    // ---------------- Pruebas existentes ----------------

    @Test
    void losFiltrosSeCodificanYNoPermitenInyectarParametros() {
        BusquedaForm f = new BusquedaForm();
        f.setCiudad("Santiago&modalidad=ONLINE");
        f.setNombre("copa #1 + 50%");
        client.buscar(f);
        String q = ultimaQuery.get();
        assertThat(q).contains("ciudad=Santiago%26modalidad%3DONLINE");
        assertThat(q).doesNotContain("&modalidad=");
        assertThat(q).contains("nombre=copa%20%231%20%2B%2050%25");
    }

    @Test
    void elJwtViajaEnElHeaderAuthorization() {
        var detalle = client.detalle(1, "abc.def.ghi");
        assertThat(ultimoAuth.get()).isEqualTo("Bearer abc.def.ghi");
        assertThat(detalle.isOnline()).isTrue();
        assertThat(detalle.fotos()).containsExactly("a.svg");
    }

    @Test
    void lasRespuestasDeErrorSeTraducen() {
        assertThatThrownBy(() -> client.detalle(2, "t"))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getTipo()).isEqualTo(ApiException.Tipo.NO_ENCONTRADO));
        assertThatThrownBy(() -> client.registrar(new ApiDtos.RegistroRequest("a", "b@c.cl", "Clave1234")))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getTipo()).isEqualTo(ApiException.Tipo.VALIDACION);
                    assertThat(e.getCampos()).containsKey("correo");
                });
        assertThatThrownBy(() -> client.login("x", "y"))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getTipo()).isEqualTo(ApiException.Tipo.DEMASIADOS_INTENTOS));
    }

    @Test
    void apiSinRespuestaSeInformaComoNoDisponible() {
        server.stop(0);
        assertThatThrownBy(() -> client.home())
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getTipo()).isEqualTo(ApiException.Tipo.NO_DISPONIBLE));
    }

    @Test
    void publicarEventoEnviaJsonYJwt() {
        var req = new ApiDtos.EventoRequest("Torneo", "Smash", "Torneo", "ONLINE", "Chile", "Santiago",
                java.time.LocalDateTime.of(2027, 1, 15, 18, 30), "Resumen del torneo", "Descripción larga",
                null, "https://twitch.tv/x", "Ninguno", "Web", "Gratis", 32);
        var creado = client.publicarEvento(req, "jwt-123");
        assertThat(creado.id()).isEqualTo(9L);
        assertThat(ultimoAuth.get()).isEqualTo("Bearer jwt-123");
        assertThat(ultimoCsrf.get()).isEqualTo("tok-123|XSRF-TOKEN=tok-123");
        assertThat(ultimoCuerpo.get()).contains("\"enlaceAcceso\":\"https://twitch.tv/x\"").contains("\"cupos\":32");
    }

    // ---------------- Endpoints publicos ----------------

    @Test
    void loginCorrectoDevuelveElTokenYEnviaCsrf() {
        // Arrange
        programar("/api/auth/login", 200, "{\"token\":\"jwt\",\"tipo\":\"Bearer\",\"expiraEn\":"
                + "\"2027-01-01T00:00:00Z\",\"username\":\"gamer1\",\"nombre\":\"Camila\",\"roles\":[\"USER\"]}");

        // Act
        ApiDtos.LoginResponse r = client.login("gamer1", "Clave1234");

        // Assert
        assertThat(r.token()).isEqualTo("jwt");
        assertThat(r.roles()).containsExactly("USER");
        assertThat(ultimoCsrf.get()).isEqualTo("tok-123|XSRF-TOKEN=tok-123");
        assertThat(ultimoCuerpo.get()).contains("\"username\":\"gamer1\"");
    }

    @Test
    void registroCorrectoDevuelveElUsuarioCreado() {
        // Arrange
        programar("/api/auth/registro", 201, USUARIO_JSON);

        // Act
        ApiDtos.Usuario u = client.registrar(new ApiDtos.RegistroRequest("Camila", "g@pixelmeet.cl", "Clave1234"));

        // Assert
        assertThat(u.username()).isEqualTo("gamer1");
        assertThat(ultimoMetodo.get()).isEqualTo("POST");
    }

    @Test
    void homeYFiltrosSeLeenSinToken() {
        // Arrange
        programar("/api/home", 200, "{\"recientes\":[],\"populares\":[],\"banners\":[]}");
        programar("/api/eventos/filtros", 200, "{\"videojuegos\":[\"Valorant\"],\"tipos\":[],\"paises\":[],"
                + "\"ciudades\":[],\"modalidades\":[\"ONLINE\"]}");

        // Act
        ApiDtos.Home home = client.home();
        ApiDtos.Filtros filtros = client.filtros();

        // Assert
        assertThat(home.compartidos()).isEmpty();
        assertThat(filtros.videojuegos()).containsExactly("Valorant");
        assertThat(ultimoAuth.get()).isNull();
    }

    @Test
    void busquedaSinFiltrosNoEnviaParametros() {
        // Arrange
        BusquedaForm vacio = new BusquedaForm();

        // Act
        List<ApiDtos.EventoResumen> eventos = client.buscar(vacio);

        // Assert
        assertThat(eventos).isEmpty();
        assertThat(ultimaQuery.get()).isNull();
    }

    // ---------------- Perfil ----------------

    @Test
    void perfilSeLeeYActualizaConElJwt() {
        // Arrange
        programar("/api/perfil", 200, PERFIL_JSON);
        var req = new ApiDtos.PerfilRequest("camirojas", "avatar-2", List.of("Valorant"), true, false, true);

        // Act
        ApiDtos.Perfil leido = client.perfil(JWT);
        ApiDtos.Perfil actualizado = client.actualizarPerfil(req, JWT);

        // Assert
        assertThat(leido.nombreUsuario()).isEqualTo("camirojas");
        assertThat(actualizado.avatar()).isEqualTo("avatar-2");
        assertThat(ultimoMetodo.get()).isEqualTo("PUT");
        assertThat(ultimoAuth.get()).isEqualTo("Bearer " + JWT);
        assertThat(ultimoCuerpo.get()).contains("\"nombreUsuario\":\"camirojas\"");
    }

    // ---------------- Comunidad ----------------

    @Test
    void comunidadSeLeeConElJwt() {
        // Arrange
        programar("/api/eventos/5/comunidad", 200, "{\"eventoId\":5,\"puedeEditar\":true,\"fotos\":[],"
                + "\"videos\":[],\"comentarios\":[],\"valoracion\":{\"promedio\":4.0,\"total\":2},"
                + "\"vecesCompartido\":3}");

        // Act
        ApiDtos.Comunidad c = client.comunidad(5, JWT);

        // Assert
        assertThat(c.puedeEditar()).isTrue();
        assertThat(c.vecesCompartido()).isEqualTo(3);
        assertThat(c.valoracion().llenas()).isEqualTo(4);
        assertThat(ultimoAuth.get()).isEqualTo("Bearer " + JWT);
    }

    @ParameterizedTest
    @CsvSource(value = {"mapa.png, mapa.png", "'   ', foto", "NULL, foto"}, nullValues = "NULL")
    void subirFotoEnviaMultipartConNombreDeArchivo(String nombre, String esperado) {
        // Arrange
        programar("/api/eventos/5/fotos", 201, "{\"id\":7,\"tipo\":\"FOTO\",\"subidoPor\":\"camirojas\"}");

        // Act
        ApiDtos.Media m = client.subirFoto(5, new byte[]{1, 2, 3}, nombre, JWT);

        // Assert
        assertThat(m.id()).isEqualTo(7L);
        assertThat(ultimoCuerpo.get()).contains("name=\"archivo\"").contains("filename=\"" + esperado + "\"");
        assertThat(ultimoCsrf.get()).isEqualTo("tok-123|XSRF-TOKEN=tok-123");
    }

    @Test
    void agregarVideoEnviaLaUrl() {
        // Arrange
        programar("/api/eventos/5/videos", 201,
                "{\"id\":8,\"tipo\":\"VIDEO\",\"plataforma\":\"YOUTUBE\",\"videoId\":\"abc\"}");

        // Act
        ApiDtos.Media m = client.agregarVideo(5, "https://youtu.be/abc", JWT);

        // Assert
        assertThat(m.urlVideo()).isEqualTo("https://www.youtube.com/watch?v=abc");
        assertThat(ultimoCuerpo.get()).contains("\"url\":\"https://youtu.be/abc\"");
    }

    @Test
    void eliminarMediaYComentarUsanDelete() {
        // Arrange
        programarVacio("/api/eventos/5/media/7");
        programarVacio("/api/eventos/5/comentarios/3");

        // Act
        client.eliminarMedia(5, 7, JWT);
        String rutaMedia = ultimaRuta.get();
        client.eliminarComentario(5, 3, JWT);

        // Assert
        assertThat(rutaMedia).isEqualTo("/api/eventos/5/media/7");
        assertThat(ultimaRuta.get()).isEqualTo("/api/eventos/5/comentarios/3");
        assertThat(ultimoMetodo.get()).isEqualTo("DELETE");
        assertThat(ultimoCsrf.get()).isEqualTo("tok-123|XSRF-TOKEN=tok-123");
    }

    @Test
    void fotoDevuelveLosBytesYSuTipo() {
        // Arrange
        respuestas.put("/api/eventos/5/media/7/contenido", new Respuesta(200, "image/png", new byte[]{9, 8}));

        // Act
        ApiDtos.Foto foto = client.foto(5, 7, JWT);

        // Assert
        assertThat(foto.datos()).containsExactly(9, 8);
        assertThat(foto.contentType()).isEqualTo("image/png");
    }

    @Test
    void fotoSinContentTypeDevuelveTipoNulo() {
        // Arrange
        respuestas.put("/api/eventos/5/media/7/contenido", new Respuesta(200, null, new byte[]{1}));

        // Act
        ApiDtos.Foto foto = client.foto(5, 7, JWT);

        // Assert
        assertThat(foto.contentType()).isNull();
    }

    @Test
    void comentarValorarYCompartirEnvianSusDatos() {
        // Arrange
        programar("/api/eventos/5/comentarios", 201,
                "{\"id\":3,\"autor\":\"camirojas\",\"texto\":\"Hola\",\"puedeEliminar\":true,"
                        + "\"estado\":\"PUBLICADO\",\"puedeReportar\":false}");
        programar("/api/eventos/5/valoracion", 200, "{\"promedio\":4.5,\"total\":2,\"miValoracion\":5}");
        programar("/api/eventos/5/compartir", 200, "{\"vecesCompartido\":4}");

        // Act
        ApiDtos.Comentario c = client.comentar(5, "Hola", JWT);
        String cuerpoComentario = ultimoCuerpo.get();
        ApiDtos.Valoracion v = client.valorar(5, 5, JWT);
        String cuerpoValoracion = ultimoCuerpo.get();
        ApiDtos.CompartirResultado r = client.compartir(5, "SITIO", "Vamos", JWT);

        // Assert
        assertThat(c.puedeEliminar()).isTrue();
        assertThat(cuerpoComentario).contains("\"texto\":\"Hola\"");
        assertThat(v.miValoracion()).isEqualTo(5);
        assertThat(cuerpoValoracion).contains("\"estrellas\":5");
        assertThat(r.vecesCompartido()).isEqualTo(4);
        assertThat(ultimoCuerpo.get()).contains("\"canal\":\"SITIO\"").contains("\"mensaje\":\"Vamos\"");
    }

    // ---------------- Administracion ----------------

    @Test
    void administracionDeUsuariosUsaLosVerbosCorrectos() {
        // Arrange
        programar("/api/admin/usuarios", 200, "[" + USUARIO_JSON + "]");
        programar("/api/admin/usuarios/2", 200, USUARIO_JSON);
        var req = new ApiDtos.UsuarioAdminRequest("Camila", "g@pixelmeet.cl", "Clave1234", false, true);

        // Act
        List<ApiDtos.Usuario> lista = client.usuarios(JWT);
        ApiDtos.Usuario uno = client.usuario(2, JWT);
        ApiDtos.Usuario actualizado = client.actualizarUsuario(2, req, JWT);
        String metodoActualizar = ultimoMetodo.get();
        programar("/api/admin/usuarios", 201, USUARIO_JSON);
        ApiDtos.Usuario creado = client.crearUsuario(req, JWT);
        String metodoCrear = ultimoMetodo.get();
        programarVacio("/api/admin/usuarios/2");
        client.eliminarUsuario(2, JWT);

        // Assert
        assertThat(lista).extracting(ApiDtos.Usuario::username).containsExactly("gamer1");
        assertThat(uno.email()).isEqualTo("g@pixelmeet.cl");
        assertThat(actualizado.id()).isEqualTo(2L);
        assertThat(metodoActualizar).isEqualTo("PUT");
        assertThat(creado.nombre()).isEqualTo("Camila");
        assertThat(metodoCrear).isEqualTo("POST");
        assertThat(ultimoMetodo.get()).isEqualTo("DELETE");
        assertThat(ultimoAuth.get()).isEqualTo("Bearer " + JWT);
    }

    // ---------------- Moderacion de comentarios ----------------

    private static final String MODERADO_JSON = "{\"id\":3,\"eventoId\":5,\"evento\":\"Copa\",\"autor\":\"diegomz\","
            + "\"autorCuenta\":\"gamer2\",\"texto\":\"hola\",\"creadoEn\":\"2026-11-20T11:00:00\","
            + "\"estado\":\"%s\",\"reportes\":2,\"motivosReporte\":[\"SPAM\",\"OFENSIVO\"],"
            + "\"moderadoPor\":\"admin\",\"moderadoEn\":\"2026-11-21T09:30:00\",\"motivoModeracion\":%s}";

    @Test
    void comentarioEnRevisionSeLeeConSuEstado() {
        // Arrange
        programar("/api/eventos/5/comentarios", 201, "{\"id\":4,\"autor\":\"camirojas\",\"texto\":\"idiota\","
                + "\"puedeEliminar\":true,\"estado\":\"EN_REVISION\",\"puedeReportar\":false}");

        // Act
        ApiDtos.Comentario c = client.comentar(5, "idiota", JWT);

        // Assert
        assertThat(c.enRevision()).isTrue();
        assertThat(c.puedeReportar()).isFalse();
    }

    @Test
    void reportarComentarioEnviaElMotivoConJwtYCsrf() {
        // Arrange
        programar("/api/eventos/5/comentarios/3/reportes", 201, "{\"reportes\":3,\"enRevision\":true}");

        // Act
        ApiDtos.ReporteResultado r = client.reportarComentario(5, 3, "SPAM", JWT);

        // Assert
        assertThat(r.reportes()).isEqualTo(3);
        assertThat(r.enRevision()).isTrue();
        assertThat(ultimoMetodo.get()).isEqualTo("POST");
        assertThat(ultimaRuta.get()).isEqualTo("/api/eventos/5/comentarios/3/reportes");
        assertThat(ultimoAuth.get()).isEqualTo("Bearer " + JWT);
        assertThat(ultimoCsrf.get()).isEqualTo("tok-123|XSRF-TOKEN=tok-123");
        assertThat(ultimoCuerpo.get()).isEqualTo("{\"motivo\":\"SPAM\"}");
    }

    @ParameterizedTest
    @CsvSource({"409, VALIDACION", "400, VALIDACION", "404, NO_ENCONTRADO", "403, PROHIBIDO"})
    void reporteRechazadoSeTraduce(int estado, ApiException.Tipo esperado) {
        // Arrange
        programar("/api/eventos/5/comentarios/3/reportes", estado,
                "{\"estado\":" + estado + ",\"mensaje\":\"Ya reportaste este comentario\"}");

        // Act + Assert
        assertThatThrownBy(() -> client.reportarComentario(5, 3, "SPAM", JWT))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getTipo()).isEqualTo(esperado);
                    assertThat(e.getMessage()).isEqualTo("Ya reportaste este comentario");
                });
    }

    @Test
    void panelDeModeracionEnviaElEstadoCodificadoYElJwt() {
        // Arrange
        programar("/api/admin/comentarios", 200, "{\"estado\":\"EN_REVISION\",\"totales\":{\"EN_REVISION\":1,"
                + "\"PUBLICADO\":4,\"RECHAZADO\":0},\"comentarios\":[" + MODERADO_JSON.formatted("EN_REVISION", "null")
                + "]}");

        // Act
        ApiDtos.PanelModeracion panel = client.panelModeracion("EN_REVISION", JWT);
        String query = ultimaQuery.get();
        client.panelModeracion("A&estado=PUBLICADO", JWT);

        // Assert
        assertThat(query).isEqualTo("estado=EN_REVISION");
        assertThat(ultimaQuery.get()).isEqualTo("estado=A%26estado%3DPUBLICADO");
        assertThat(ultimoMetodo.get()).isEqualTo("GET");
        assertThat(ultimoAuth.get()).isEqualTo("Bearer " + JWT);
        assertThat(panel.totales()).containsEntry("PUBLICADO", 4L);
        assertThat(panel.comentarios()).singleElement().satisfies(c -> {
            assertThat(c.autorCuenta()).isEqualTo("gamer2");
            assertThat(c.reportes()).isEqualTo(2);
            assertThat(c.motivosReporte()).containsExactly("SPAM", "OFENSIVO");
            assertThat(c.motivoModeracion()).isNull();
        });
    }

    @Test
    void aprobarYRechazarEnvianLaDecisionConJwtYCsrf() {
        // Arrange
        programar("/api/admin/comentarios/3/aprobar", 200, MODERADO_JSON.formatted("PUBLICADO", "null"));
        programar("/api/admin/comentarios/3/rechazar", 200, MODERADO_JSON.formatted("RECHAZADO", "\"Insultos\""));

        // Act
        ApiDtos.ComentarioModeracion aprobado = client.aprobarComentario(3, null, JWT);
        String rutaAprobar = ultimaRuta.get();
        String cuerpoAprobar = ultimoCuerpo.get();
        ApiDtos.ComentarioModeracion rechazado = client.rechazarComentario(3, "Insultos", JWT);

        // Assert
        assertThat(aprobado.estado()).isEqualTo("PUBLICADO");
        assertThat(rutaAprobar).isEqualTo("/api/admin/comentarios/3/aprobar");
        assertThat(cuerpoAprobar).doesNotContain("Insultos");
        assertThat(rechazado.estado()).isEqualTo("RECHAZADO");
        assertThat(rechazado.motivoModeracion()).isEqualTo("Insultos");
        assertThat(ultimaRuta.get()).isEqualTo("/api/admin/comentarios/3/rechazar");
        assertThat(ultimoMetodo.get()).isEqualTo("POST");
        assertThat(ultimoCuerpo.get()).isEqualTo("{\"motivo\":\"Insultos\"}");
        assertThat(ultimoAuth.get()).isEqualTo("Bearer " + JWT);
        assertThat(ultimoCsrf.get()).isEqualTo("tok-123|XSRF-TOKEN=tok-123");
    }

    @Test
    void erroresDeModeracionSeTraducen() {
        // Arrange
        programar("/api/admin/comentarios/3/aprobar", 409,
                "{\"estado\":409,\"mensaje\":\"El comentario ya está publicado\"}");
        programar("/api/admin/comentarios", 403, "{\"estado\":403,\"mensaje\":\"Acceso denegado\"}");
        // /api/admin/comentarios/99/rechazar no esta programada: el servidor responde 404.

        // Act + Assert
        assertThatThrownBy(() -> client.aprobarComentario(3, null, JWT))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getTipo()).isEqualTo(ApiException.Tipo.VALIDACION);
                    assertThat(e.getMessage()).isEqualTo("El comentario ya está publicado");
                });
        assertThatThrownBy(() -> client.rechazarComentario(99, "x", JWT))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getTipo()).isEqualTo(ApiException.Tipo.NO_ENCONTRADO));
        assertThatThrownBy(() -> client.panelModeracion("EN_REVISION", JWT))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getTipo()).isEqualTo(ApiException.Tipo.PROHIBIDO));
    }

    @Test
    void sinTokenCsrfNoSeEnviaLaDecision() {
        // Arrange
        modoCsrf.set("sinCookie");

        // Act + Assert
        assertThatThrownBy(() -> client.rechazarComentario(3, "x", JWT))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getTipo()).isEqualTo(ApiException.Tipo.NO_DISPONIBLE));
        assertThatThrownBy(() -> client.reportarComentario(5, 3, "SPAM", JWT))
                .isInstanceOf(ApiException.class);
        assertThat(ultimaRuta.get()).isNull();
    }

    // ---------------- Traduccion de errores ----------------

    @ParameterizedTest
    @CsvSource({"400, VALIDACION", "401, NO_AUTENTICADO", "403, PROHIBIDO", "404, NO_ENCONTRADO",
            "409, VALIDACION", "429, DEMASIADOS_INTENTOS", "500, NO_DISPONIBLE", "503, NO_DISPONIBLE"})
    void cadaEstadoHttpSeTraduceAUnTipoDeError(int estado, ApiException.Tipo esperado) {
        // Arrange
        programar("/api/home", estado, "{\"estado\":" + estado + ",\"mensaje\":\"Mensaje de la API\"}");

        // Act + Assert
        assertThatThrownBy(() -> client.home())
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getTipo()).isEqualTo(esperado);
                    assertThat(e.getMessage()).isEqualTo("Mensaje de la API");
                    assertThat(e.getCampos()).isEmpty();
                });
    }

    @ParameterizedTest
    @ValueSource(strings = {"<html>Error interno</html>", "{\"estado\":500}"})
    void errorSinMensajeLegibleUsaElCodigoHttp(String cuerpo) {
        // Arrange
        programar("/api/home", 500, cuerpo);

        // Act + Assert
        assertThatThrownBy(() -> client.home())
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getTipo()).isEqualTo(ApiException.Tipo.NO_DISPONIBLE);
                    assertThat(e.getMessage()).isEqualTo("Error 500");
                });
    }

    @Test
    void respuestaExitosaIlegibleSeInformaComoNoDisponible() {
        // Arrange
        programar("/api/home", 200, "esto no es json");

        // Act + Assert
        assertThatThrownBy(() -> client.home())
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getTipo()).isEqualTo(ApiException.Tipo.NO_DISPONIBLE);
                    assertThat(e.getCause()).isNotNull();
                });
    }

    @ParameterizedTest
    @ValueSource(strings = {"sinCookie", "sinCuerpo"})
    void sinTokenCsrfNoSeEnviaLaPeticion(String modo) {
        // Arrange
        modoCsrf.set(modo);

        // Act + Assert
        assertThatThrownBy(() -> client.comentar(5, "Hola", JWT))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getTipo()).isEqualTo(ApiException.Tipo.NO_DISPONIBLE));
        assertThat(ultimaRuta.get()).isNull();
    }
}
