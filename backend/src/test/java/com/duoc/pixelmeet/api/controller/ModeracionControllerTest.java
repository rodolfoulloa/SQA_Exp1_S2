package com.duoc.pixelmeet.api.controller;

import com.duoc.pixelmeet.api.ApiTestBase;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * [Privada, solo ADMIN] Moderacion de comentarios a traves de la API real: filtro automatico, reportes de usuarios,
 * visibilidad y decisiones del administrador. Cada prueba corre en una transaccion que se revierte.
 */
@Transactional
class ModeracionControllerTest extends ApiTestBase {

    private static final String PANEL = "/api/admin/comentarios";
    private static final long EVENTO = 2L;

    @PersistenceContext
    private EntityManager em;

    private long comentar(String token, String texto) throws Exception {
        String res = mvc.perform(post("/api/eventos/{id}/comentarios", EVENTO).with(csrf())
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"" + texto + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(res, "$.id")).longValue();
    }

    private ResultActions reportar(String token, long comentarioId, String motivo) throws Exception {
        return mvc.perform(post("/api/eventos/{id}/comentarios/{c}/reportes", EVENTO, comentarioId).with(csrf())
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"" + motivo + "\"}"));
    }

    private ResultActions comunidad(String token) throws Exception {
        return mvc.perform(get("/api/eventos/{id}/comunidad", EVENTO).header("Authorization", bearer(token)))
                .andExpect(status().isOk());
    }

    private static String delComentario(long id, String campo) {
        return "$.comentarios[?(@.id == " + id + ")]" + (campo == null ? "" : "." + campo);
    }

    /** Crea por la API un tercer usuario normal (USER) y devuelve su token. */
    private String tercerUsuario(String tokenAdmin) throws Exception {
        mvc.perform(post("/api/admin/usuarios").with(csrf()).header("Authorization", bearer(tokenAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Tercer Gamer\",\"correo\":\"tercero@pixelmeet.cl\","
                                + "\"password\":\"Clave1234\",\"admin\":false,\"activo\":true}"))
                .andExpect(status().isCreated());
        return login("tercero@pixelmeet.cl", "Clave1234");
    }

    // ---------------- Filtro automatico ----------------

    @Test
    void comentarioConInsultoQuedaEnRevisionYSoloLoVeSuAutor() throws Exception {
        // Arrange
        String autor = login("gamer1", "Gamer123!");
        String otro = login("gamer2", "Gamer123!");

        // Act
        String res = mvc.perform(post("/api/eventos/{id}/comentarios", EVENTO).with(csrf())
                        .header("Authorization", bearer(autor))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"texto\":\"Eres un 1D10T4\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("EN_REVISION"))
                .andExpect(jsonPath("$.puedeReportar").value(false))
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(res, "$.id")).longValue();

        // Assert
        comunidad(otro).andExpect(jsonPath(delComentario(id, null)).isEmpty());
        comunidad(autor).andExpect(jsonPath(delComentario(id, "estado")).value("EN_REVISION"))
                .andExpect(jsonPath(delComentario(id, "puedeEliminar")).value(true));
        mvc.perform(get(PANEL).header("Authorization", bearer(login("admin", "Admin123!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("EN_REVISION"))
                .andExpect(jsonPath("$.totales.EN_REVISION", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath(delComentario(id, "motivoRevision")).value("Filtro automático: lenguaje ofensivo"))
                .andExpect(jsonPath(delComentario(id, "autorCuenta")).value("gamer1"));
    }

    @Test
    void comentarioAdecuadoSePublicaYOtroUsuarioPuedeReportarlo() throws Exception {
        // Arrange
        String autor = login("gamer1", "Gamer123!");

        // Act
        long id = comentar(autor, "Nos vemos en la final, gg");

        // Assert
        comunidad(login("gamer2", "Gamer123!"))
                .andExpect(jsonPath(delComentario(id, "estado")).value("PUBLICADO"))
                .andExpect(jsonPath(delComentario(id, "puedeReportar")).value(true));
        comunidad(autor).andExpect(jsonPath(delComentario(id, "puedeReportar")).value(false));
    }

    // ---------------- Reportes ----------------

    @Test
    void reportarElPropioComentarioDevuelve400YDosVeces409() throws Exception {
        // Arrange
        String autor = login("gamer1", "Gamer123!");
        String otro = login("gamer2", "Gamer123!");
        long id = comentar(autor, "Comentario normal");

        // Act / Assert
        reportar(autor, id, "OFENSIVO")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.comentario").value("No puedes reportar tu propio comentario"));
        reportar(otro, id, "SPAM")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportes").value(1))
                .andExpect(jsonPath("$.enRevision").value(false));
        reportar(otro, id, "OFENSIVO")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.campos.comentario").value("Ya reportaste este comentario"));
        comunidad(otro).andExpect(jsonPath(delComentario(id, "puedeReportar")).value(false));
    }

    @Test
    void reporteSinMotivoOConMotivoDesconocidoDevuelve400() throws Exception {
        // Arrange
        String otro = login("gamer2", "Gamer123!");
        long id = comentar(login("gamer1", "Gamer123!"), "Comentario normal");

        // Act / Assert
        mvc.perform(post("/api/eventos/{id}/comentarios/{c}/reportes", EVENTO, id).with(csrf())
                        .header("Authorization", bearer(otro))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.motivo").value("Indica el motivo del reporte"));
        reportar(otro, id, "NO_ME_GUSTA").andExpect(status().isBadRequest());
        reportar(otro, 999_999L, "SPAM").andExpect(status().isNotFound());
    }

    @Test
    void conTresReportesDeUsuariosDistintosElComentarioSeOculta() throws Exception {
        // Arrange
        String admin = login("admin", "Admin123!");
        String autor = login("gamer1", "Gamer123!");
        String gamer2 = login("gamer2", "Gamer123!");
        String tercero = tercerUsuario(admin);
        long id = comentar(autor, "Compren en mi pagina externa");

        // Act
        reportar(gamer2, id, "SPAM").andExpect(jsonPath("$.reportes").value(1));
        reportar(tercero, id, "SPAM").andExpect(jsonPath("$.enRevision").value(false));
        comunidad(gamer2).andExpect(jsonPath(delComentario(id, "estado")).value("PUBLICADO"));
        reportar(admin, id, "ODIO_O_ACOSO")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reportes").value(3))
                .andExpect(jsonPath("$.enRevision").value(true));

        // Assert
        comunidad(gamer2).andExpect(jsonPath(delComentario(id, null)).isEmpty());
        comunidad(tercero).andExpect(jsonPath(delComentario(id, null)).isEmpty());
        comunidad(autor).andExpect(jsonPath(delComentario(id, "estado")).value("EN_REVISION"));
        mvc.perform(get(PANEL).header("Authorization", bearer(admin)))
                .andExpect(jsonPath(delComentario(id, "reportes")).value(3))
                .andExpect(jsonPath(delComentario(id, "motivoRevision")).value("Reportado por 3 usuarios"));
        // Un comentario oculto ya no se puede seguir reportando.
        reportar(login("gamer2", "Gamer123!"), id, "SPAM").andExpect(status().isNotFound());
    }

    @Test
    void unUsuarioQueReportoTieneActividadYNoSePuedeEliminar() throws Exception {
        // Arrange
        String admin = login("admin", "Admin123!");
        String tercero = tercerUsuario(admin);
        long id = comentar(login("gamer1", "Gamer123!"), "Comentario normal");
        reportar(tercero, id, "SPAM").andExpect(status().isCreated());
        String usuarios = mvc.perform(get("/api/admin/usuarios").header("Authorization", bearer(admin)))
                .andReturn().getResponse().getContentAsString();
        Number terceroId = JsonPath.<java.util.List<Number>>read(usuarios,
                "$[?(@.username == 'tercero@pixelmeet.cl')].id").getFirst();

        // Act / Assert
        mvc.perform(delete("/api/admin/usuarios/{id}", terceroId).with(csrf()).header("Authorization", bearer(admin)))
                .andExpect(status().isConflict());
    }

    @Test
    void elAutorPuedeEliminarUnComentarioReportado() throws Exception {
        // Arrange
        String autor = login("gamer1", "Gamer123!");
        long id = comentar(autor, "Comentario normal");
        reportar(login("gamer2", "Gamer123!"), id, "OFENSIVO").andExpect(status().isCreated());
        // Fin de la peticion anterior: en la aplicacion cada peticion tiene su propia transaccion y su propio
        // contexto de persistencia; aqui la prueba comparte uno solo, asi que se vacia para simularlo.
        em.flush();
        em.clear();

        // Act / Assert
        mvc.perform(delete("/api/eventos/{id}/comentarios/{c}", EVENTO, id).with(csrf())
                        .header("Authorization", bearer(autor)))
                .andExpect(status().isNoContent());
        comunidad(autor).andExpect(jsonPath(delComentario(id, null)).isEmpty());
    }

    // ---------------- Acceso ----------------

    @Test
    void unUsuarioNormalNoPuedeModerar() throws Exception {
        // Arrange
        String token = login("gamer1", "Gamer123!");

        // Act / Assert
        mvc.perform(get(PANEL).header("Authorization", bearer(token))).andExpect(status().isForbidden());
        mvc.perform(post(PANEL + "/1/aprobar").with(csrf()).header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
        mvc.perform(post(PANEL + "/1/rechazar").with(csrf()).header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
        mvc.perform(get(PANEL)).andExpect(status().isUnauthorized());
    }

    @Test
    void sinTokenCsrfNoSeModeraNiSeReporta() throws Exception {
        // Arrange
        String admin = login("admin", "Admin123!");
        long id = comentar(login("gamer1", "Gamer123!"), "Eres un idiota");

        // Act / Assert
        mvc.perform(post(PANEL + "/{id}/aprobar", id).header("Authorization", bearer(admin)))
                .andExpect(status().isForbidden());
        mvc.perform(post(PANEL + "/{id}/rechazar", id).header("Authorization", bearer(admin)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/eventos/{id}/comentarios/{c}/reportes", EVENTO, id)
                        .header("Authorization", bearer(login("gamer2", "Gamer123!")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"SPAM\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get(PANEL).header("Authorization", bearer(admin)))
                .andExpect(jsonPath(delComentario(id, "estado")).value("EN_REVISION"));
    }

    // ---------------- Decisiones del administrador ----------------

    @Test
    void adminApruebaUnComentarioEnRevisionYVuelveAVerse() throws Exception {
        // Arrange
        String admin = login("admin", "Admin123!");
        String otro = login("gamer2", "Gamer123!");
        long id = comentar(login("gamer1", "Gamer123!"), "Ese jugador es un estupido");

        // Act
        mvc.perform(post(PANEL + "/{id}/aprobar", id).with(csrf()).header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("PUBLICADO"))
                .andExpect(jsonPath("$.moderadoPor").value("admin"))
                .andExpect(jsonPath("$.moderadoEn").exists())
                .andExpect(jsonPath("$.motivoModeracion").doesNotExist());

        // Assert
        comunidad(otro).andExpect(jsonPath(delComentario(id, "estado")).value("PUBLICADO"))
                .andExpect(jsonPath(delComentario(id, "puedeReportar")).value(true));
        mvc.perform(get(PANEL).param("estado", "PUBLICADO").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.estado").value("PUBLICADO"))
                .andExpect(jsonPath(delComentario(id, "moderadoPor")).value("admin"));
    }

    @Test
    void aprobarUnComentarioReportadoDescartaSusReportes() throws Exception {
        // Arrange
        String admin = login("admin", "Admin123!");
        String gamer2 = login("gamer2", "Gamer123!");
        String tercero = tercerUsuario(admin);
        long id = comentar(login("gamer1", "Gamer123!"), "Opinion polemica pero valida");
        reportar(gamer2, id, "OFENSIVO");
        reportar(tercero, id, "OFENSIVO");
        reportar(admin, id, "OFENSIVO").andExpect(jsonPath("$.enRevision").value(true));

        // Act
        mvc.perform(post(PANEL + "/{id}/aprobar", id).with(csrf()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"  Es una opinion  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportes").value(0))
                .andExpect(jsonPath("$.motivoModeracion").value("Es una opinion"));

        // Assert
        comunidad(gamer2).andExpect(jsonPath(delComentario(id, "puedeReportar")).value(true));
        reportar(gamer2, id, "SPAM").andExpect(jsonPath("$.reportes").value(1));
    }

    @Test
    void adminRechazaUnComentarioYQuedaOcultoParaTodos() throws Exception {
        // Arrange
        String admin = login("admin", "Admin123!");
        String autor = login("gamer1", "Gamer123!");
        long id = comentar(autor, "Vendo cuentas robadas baratas");

        // Act
        mvc.perform(post(PANEL + "/{id}/rechazar", id).with(csrf()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"motivo\":\"Contenido ilegal\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECHAZADO"))
                .andExpect(jsonPath("$.motivoRevision").value("Filtro automático: contenido ilegal"))
                .andExpect(jsonPath("$.motivoModeracion").value("Contenido ilegal"));

        // Assert
        comunidad(autor).andExpect(jsonPath(delComentario(id, null)).isEmpty());
        comunidad(login("gamer2", "Gamer123!")).andExpect(jsonPath(delComentario(id, null)).isEmpty());
        mvc.perform(get(PANEL).param("estado", "RECHAZADO").header("Authorization", bearer(admin)))
                .andExpect(jsonPath("$.totales.RECHAZADO", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath(delComentario(id, "estado")).value("RECHAZADO"));
    }

    @Test
    void adminPuedeRechazarUnComentarioYaPublicado() throws Exception {
        // Arrange
        String admin = login("admin", "Admin123!");
        String otro = login("gamer2", "Gamer123!");
        long id = comentar(login("gamer1", "Gamer123!"), "Comentario que se colo");

        // Act
        mvc.perform(post(PANEL + "/{id}/rechazar", id).with(csrf()).header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("RECHAZADO"));

        // Assert
        comunidad(otro).andExpect(jsonPath(delComentario(id, null)).isEmpty());
    }

    @Test
    void decisionesInvalidasDevuelven400O404() throws Exception {
        // Arrange
        String admin = login("admin", "Admin123!");
        long id = comentar(login("gamer1", "Gamer123!"), "Eres un idiota");

        // Act / Assert
        mvc.perform(post(PANEL + "/{id}/rechazar", id).with(csrf()).header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivo\":\"" + "a".repeat(201) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.motivo").exists());
        mvc.perform(post(PANEL + "/999999/aprobar").with(csrf()).header("Authorization", bearer(admin)))
                .andExpect(status().isNotFound());
        mvc.perform(get(PANEL).param("estado", "BORRADO").header("Authorization", bearer(admin)))
                .andExpect(status().isBadRequest());
    }
}
