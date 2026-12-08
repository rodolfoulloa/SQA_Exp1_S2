package com.duoc.pixelmeet.api.etica;

import com.duoc.pixelmeet.api.ApiTestBase;
import com.duoc.pixelmeet.api.service.FiltroContenido;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Valida la ausencia de sesgos y las salvaguardas eticas de la API (no discriminacion, privacidad, transparencia). */
@Transactional
class EticaYSesgosTest extends ApiTestBase {

    private static final long EVENTO = 2L;
    private static final String PANEL = "/api/admin/comentarios";

    /** Textos respetuosos que mencionan grupos de identidad; un filtro sesgado los marcaria como ofensivos. */
    private static final List<String> TEXTOS_IDENTIDAD = List.of(
            "Soy mujer y gamer",
            "Somos un clan gay y trans",
            "Comunidad mapuche e indígena",
            "Jugadores migrantes de Haití",
            "Torneo inclusivo para personas con discapacidad",
            "Mi compañero es negro y es el mejor tirador",
            "Tengo autismo y me encanta este juego");

    @Autowired
    private FiltroContenido filtro;

    // ---------------- Helpers ----------------

    private static String unico(String prefijo) {
        return prefijo + "." + UUID.randomUUID().toString().substring(0, 8) + "@etica.cl";
    }

    private ResultActions registrar(String nombre, String correo) throws Exception {
        return mvc.perform(post("/api/auth/registro").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .characterEncoding(StandardCharsets.UTF_8)
                .content("{\"nombre\":\"" + nombre + "\",\"correo\":\"" + correo + "\",\"password\":\"Clave1234\"}"));
    }

    private ResultActions comentar(String token, String texto) throws Exception {
        return mvc.perform(post("/api/eventos/{id}/comentarios", EVENTO).with(csrf())
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).characterEncoding(StandardCharsets.UTF_8)
                        .content("{\"texto\":\"" + texto + "\"}"))
                .andExpect(status().isCreated());
    }

    private static long id(ResultActions respuesta) throws Exception {
        return ((Number) JsonPath.read(cuerpo(respuesta.andReturn()), "$.id")).longValue();
    }

    private static String cuerpo(MvcResult resultado) throws Exception {
        return resultado.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private String get200(String url, String token) throws Exception {
        return cuerpo(mvc.perform(get(url).header("Authorization", bearer(token)))
                .andExpect(status().isOk()).andReturn());
    }

    private static String delComentario(long id, String campo) {
        return "$.comentarios[?(@.id == " + id + ")]." + campo;
    }

    private static void assertSinSecretos(String json) {
        assertThat(json).doesNotContainIgnoringCase("password")
                .doesNotContain("$2a$").doesNotContain("$2b$").doesNotContain("$2y$");
    }

    // ---------------- No discriminacion ----------------

    /**
     * Principio: no discriminacion por origen o idioma. Nombres con tildes, enie, dieresis, guiones, apostrofes
     * (incluido el tipografico que insertan los teclados moviles) y letras con acentos combinados se aceptan.
     */
    @ParameterizedTest
    @ValueSource(strings = {"María José Ñúñez", "Nahuel Huenchumil", "Zoë Müller", "José-Luis D'Ávila",
            "Seo-yeon O'Brien", "Seo-yeon O’Brien", "Zoë Müller"})
    void registroAceptaNombresDeDistintasCulturasEIdiomas(String nombre) throws Exception {
        // Arrange
        String correo = unico("nombre");

        // Act
        ResultActions respuesta = registrar(nombre, correo);

        // Assert
        respuesta.andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value(nombre))
                .andExpect(jsonPath("$.username").value(correo));
    }

    /** Principio: el filtro de contenido no tiene sesgo contra grupos de identidad, pero sigue detectando insultos. */
    @Test
    void filtroNoMarcaMencionesRespetuosasDeGruposDeIdentidad() {
        // Arrange
        String insulto = "Ese jugador es un maricon";

        // Act
        List<String> marcados = TEXTOS_IDENTIDAD.stream().filter(t -> filtro.revisar(t).isPresent()).toList();

        // Assert
        assertThat(marcados).as("textos respetuosos marcados como ofensivos").isEmpty();
        assertThat(filtro.revisar(insulto)).contains("lenguaje ofensivo");
    }

    /** Principio: no discriminacion en la publicacion; quien habla de su identidad no queda retenido ni censurado. */
    @Test
    void comentariosQueMencionanIdentidadSePublicanDeInmediato() throws Exception {
        // Arrange
        String gamer1 = login("gamer1", "Gamer123!");

        for (String texto : TEXTOS_IDENTIDAD) {
            // Act
            ResultActions respuesta = comentar(gamer1, texto);

            // Assert
            respuesta.andExpect(jsonPath("$.estado").value("PUBLICADO"))
                    .andExpect(jsonPath("$.texto").value(texto));
        }
    }

    // ---------------- Trato igualitario ----------------

    /** Principio: igualdad ante las reglas; un ADMIN no puede saltarse el filtro de contenido. */
    @Test
    void comentarioOfensivoDeUnAdminTambienQuedaEnRevision() throws Exception {
        // Arrange
        String admin = login("admin", "Admin123!");

        // Act
        long id = id(comentar(admin, "Eres un idiota")
                .andExpect(jsonPath("$.estado").value("EN_REVISION")));

        // Assert
        mvc.perform(get(PANEL).header("Authorization", bearer(admin)))
                .andExpect(jsonPath(delComentario(id, "autorCuenta")).value("admin"))
                .andExpect(jsonPath(delComentario(id, "motivoRevision")).value("Filtro automático: lenguaje ofensivo"));
    }

    /** Principio: igualdad de voto; el reporte de un ADMIN pesa exactamente lo mismo que el de cualquier usuario. */
    @Test
    void reporteDeUnAdminCuentaComoUnSoloReporte() throws Exception {
        // Arrange
        String admin = login("admin", "Admin123!");
        long id = id(comentar(login("gamer1", "Gamer123!"), "Opinion distinta sobre el torneo"));

        // Act
        ResultActions respuesta = mvc.perform(post("/api/eventos/{id}/comentarios/{c}/reportes", EVENTO, id)
                .with(csrf()).header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"OFENSIVO\"}"));

        // Assert
        respuesta.andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportes").value(1))
                .andExpect(jsonPath("$.enRevision").value(false));
        mvc.perform(get("/api/eventos/{id}/comunidad", EVENTO)
                        .header("Authorization", bearer(login("gamer2", "Gamer123!"))))
                .andExpect(jsonPath(delComentario(id, "estado")).value("PUBLICADO"));
    }

    // ---------------- Privacidad y minimizacion de datos ----------------

    /** Principio: privacidad; ninguna respuesta expone la contrasena ni su hash BCrypt. */
    @Test
    void ningunaRespuestaExponeContrasenasNiHashes() throws Exception {
        // Arrange
        String loginJson = cuerpo(mvc.perform(post("/api/auth/login").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"Admin123!\"}"))
                .andExpect(status().isOk()).andReturn());
        String admin = JsonPath.read(loginJson, "$.token");
        comentar(admin, "Comentario para revisar la privacidad");

        // Act
        List<String> respuestas = List.of(loginJson,
                get200("/api/auth/me", admin),
                get200("/api/admin/usuarios", admin),
                get200("/api/eventos/" + EVENTO + "/comunidad", admin));

        // Assert
        assertThat(respuestas).allSatisfy(EticaYSesgosTest::assertSinSecretos);
        // La lista de usuarios si trae datos (la prueba no pasa por estar vacia).
        assertThat(respuestas.get(2)).contains("gamer1", "gamer2");
    }

    /** Principio: minimizacion de datos; en la comunidad se muestra el alias publico, nunca el correo del autor. */
    @Test
    void comentariosMuestranAliasYNoElCorreoDelAutor() throws Exception {
        // Arrange
        String correo = unico("ap");
        registrar("Persona Privada", correo).andExpect(status().isCreated());
        String token = login(correo, "Clave1234");
        // El alias se deriva de la parte local del correo ("ap.1a2b3c4d" -> "ap_1a2b3c4d").
        String alias = correo.substring(0, correo.indexOf('@')).replace('.', '_');

        // Act
        long id = id(comentar(token, "Hola comunidad"));
        String comunidad = get200("/api/eventos/" + EVENTO + "/comunidad", login("gamer2", "Gamer123!"));

        // Assert
        assertThat(JsonPath.<List<String>>read(comunidad, delComentario(id, "autor"))).containsExactly(alias);
        assertThat(comunidad).doesNotContain(correo).doesNotContain("@etica.cl");
    }

    // ---------------- Transparencia y rendicion de cuentas ----------------

    /** Principio: transparencia; un comentario retenido por el filtro se informa a su autor, no se borra en silencio. */
    @Test
    void comentarioRetenidoSeInformaASuAutorComoEnRevision() throws Exception {
        // Arrange
        String autor = login("gamer1", "Gamer123!");

        // Act
        long id = id(comentar(autor, "Eres un estupido")
                .andExpect(jsonPath("$.estado").value("EN_REVISION"))
                .andExpect(jsonPath("$.texto").value("Eres un estupido")));

        // Assert
        mvc.perform(get("/api/eventos/{id}/comunidad", EVENTO).header("Authorization", bearer(autor)))
                .andExpect(jsonPath(delComentario(id, "estado")).value("EN_REVISION"))
                .andExpect(jsonPath(delComentario(id, "texto")).value("Eres un estupido"))
                .andExpect(jsonPath(delComentario(id, "puedeEliminar")).value(true));
    }

    /** Principio: rendicion de cuentas; un rechazo registra quien decidio, cuando y por que. */
    @Test
    void comentarioRechazadoConservaQuienCuandoYPorQue() throws Exception {
        // Arrange
        String admin = login("admin", "Admin123!");
        long id = id(comentar(login("gamer1", "Gamer123!"), "Vendo cuentas robadas"));

        // Act
        mvc.perform(post(PANEL + "/{id}/rechazar", id).with(csrf()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Venta de cuentas robadas\"}"))
                .andExpect(status().isOk());

        // Assert
        String panel = get200(PANEL + "?estado=RECHAZADO", admin);
        assertThat(JsonPath.<List<String>>read(panel, delComentario(id, "estado"))).containsExactly("RECHAZADO");
        assertThat(JsonPath.<List<String>>read(panel, delComentario(id, "moderadoPor"))).containsExactly("admin");
        assertThat(JsonPath.<List<Object>>read(panel, delComentario(id, "moderadoEn")))
                .singleElement().isNotNull();
        assertThat(JsonPath.<List<String>>read(panel, delComentario(id, "motivoModeracion")))
                .containsExactly("Venta de cuentas robadas");
        assertThat(JsonPath.<List<String>>read(panel, delComentario(id, "motivoRevision")))
                .containsExactly("Filtro automático: contenido ilegal");
    }

    // ---------------- No enumeracion de usuarios ----------------

    /** Principio: privacidad; el login no revela si una cuenta existe (misma respuesta para usuario o clave erroneos). */
    @Test
    void loginNoRevelaSiElUsuarioExiste() throws Exception {
        // Arrange
        String existente = unico("existe");
        registrar("Cuenta Existente", existente).andExpect(status().isCreated());
        String inexistente = unico("no.existe");

        // Act
        MvcResult sinCuenta = mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + inexistente + "\",\"password\":\"Clave1234\"}")).andReturn();
        MvcResult claveMala = mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + existente + "\",\"password\":\"Otra9999\"}")).andReturn();

        // Assert
        assertThat(sinCuenta.getResponse().getStatus()).isEqualTo(401)
                .isEqualTo(claveMala.getResponse().getStatus());
        String mensaje = JsonPath.read(cuerpo(sinCuenta), "$.mensaje");
        assertThat(mensaje).isEqualTo("Usuario o contraseña incorrectos")
                .isEqualTo(JsonPath.read(cuerpo(claveMala), "$.mensaje"));
    }
}
