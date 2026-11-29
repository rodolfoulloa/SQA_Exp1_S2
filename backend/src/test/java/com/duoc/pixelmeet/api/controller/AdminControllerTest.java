package com.duoc.pixelmeet.api.controller;

import com.duoc.pixelmeet.api.ApiTestBase;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.contains;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * [Privada, solo ADMIN] Gestion de usuarios a traves de la API real (seguridad, validacion y BD).
 * Cada prueba corre en una transaccion que se revierte, para no alterar los datos de las demas.
 */
@Transactional
class AdminControllerTest extends ApiTestBase {

    private static final String URL = "/api/admin/usuarios";

    private String json(String nombre, String correo, String password, boolean admin, Boolean activo) {
        return "{\"nombre\":\"" + nombre + "\",\"correo\":\"" + correo + "\",\"password\":"
                + (password == null ? "null" : "\"" + password + "\"") + ",\"admin\":" + admin
                + ",\"activo\":" + activo + "}";
    }

    private long crear(String token, String correo, boolean admin) throws Exception {
        String res = mvc.perform(post(URL).with(csrf()).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Usuario Prueba", correo, "Clave1234", admin, true)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(res, "$.id")).longValue();
    }

    @Test
    void adminCreaUnUsuarioQuePuedeIniciarSesion() throws Exception {
        // Arrange
        String token = login("admin", "Admin123!");
        // Act
        mvc.perform(post(URL).with(csrf()).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Valentina Soto", "Valentina.Soto@Admin.cl", "Clave1234", false, null)))
                // Assert
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("valentina.soto@admin.cl"))
                .andExpect(jsonPath("$.activo").value(true))
                .andExpect(jsonPath("$.roles", contains("USER")))
                .andExpect(jsonPath("$.password").doesNotExist());
        login("valentina.soto@admin.cl", "Clave1234");
    }

    @Test
    void adminCreaOtroAdministrador() throws Exception {
        String token = login("admin", "Admin123!");
        long id = crear(token, "admin2@pixelmeet.cl", true);
        mvc.perform(get(URL + "/" + id).header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles", contains("ADMIN", "USER")));
        String tokenAdmin2 = login("admin2@pixelmeet.cl", "Clave1234");
        mvc.perform(get(URL).header("Authorization", bearer(tokenAdmin2))).andExpect(status().isOk());
    }

    @Test
    void crearSinContrasenaOConContrasenaDebilDevuelve400() throws Exception {
        String token = login("admin", "Admin123!");
        mvc.perform(post(URL).with(csrf()).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Sin Clave", "sinclave@pixelmeet.cl", null, false, true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.password").exists());
        mvc.perform(post(URL).with(csrf()).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("<script>", "no-es-correo", "123", false, true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.nombre").exists())
                .andExpect(jsonPath("$.campos.correo").exists())
                .andExpect(jsonPath("$.campos.password").exists());
    }

    @Test
    void correoDuplicadoDevuelve409() throws Exception {
        String token = login("admin", "Admin123!");
        mvc.perform(post(URL).with(csrf()).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Copia", "GAMER1@pixelmeet.cl", "Clave1234", false, true)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.campos.correo").exists());
    }

    @Test
    void unUsuarioNormalNoPuedeGestionarUsuarios() throws Exception {
        String token = login("gamer1", "Gamer123!");
        mvc.perform(post(URL).with(csrf()).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Intruso", "intruso@pixelmeet.cl", "Clave1234", true, true)))
                .andExpect(status().isForbidden());
        mvc.perform(delete(URL + "/1").with(csrf()).header("Authorization", bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void sinTokenCsrfNoSeModificanUsuarios() throws Exception {
        String token = login("admin", "Admin123!");
        mvc.perform(post(URL).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Sin Csrf", "sincsrf@pixelmeet.cl", "Clave1234", false, true)))
                .andExpect(status().isForbidden());
    }

    @Test
    void desactivarUnaCuentaImpideIniciarSesion() throws Exception {
        String token = login("admin", "Admin123!");
        long id = crear(token, "temporal@pixelmeet.cl", false);
        mvc.perform(put(URL + "/" + id).with(csrf()).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Usuario Prueba", "temporal@pixelmeet.cl", "", false, false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activo").value(false));
        mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"temporal@pixelmeet.cl\",\"password\":\"Clave1234\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void editarCambiaCorreoRolYContrasena() throws Exception {
        String token = login("admin", "Admin123!");
        long id = crear(token, "editar@pixelmeet.cl", false);
        mvc.perform(put(URL + "/" + id).with(csrf()).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Nombre Nuevo", "editado@pixelmeet.cl", "OtraClave99", true, true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Nombre Nuevo"))
                .andExpect(jsonPath("$.username").value("editado@pixelmeet.cl"))
                .andExpect(jsonPath("$.roles", contains("ADMIN", "USER")));
        login("editado@pixelmeet.cl", "OtraClave99");
    }

    @Test
    void elAdministradorNoPuedeQuitarseSuRolNiDesactivarseNiEliminarse() throws Exception {
        String token = login("admin", "Admin123!");
        mvc.perform(put(URL + "/1").with(csrf()).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Administrador PixelMeet", "admin@pixelmeet.cl", "", false, true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.admin").exists());
        mvc.perform(put(URL + "/1").with(csrf()).header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json("Administrador PixelMeet", "admin@pixelmeet.cl", "", true, false)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.activo").exists());
        mvc.perform(delete(URL + "/1").with(csrf()).header("Authorization", bearer(token)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void eliminaUnaCuentaSinActividad() throws Exception {
        String token = login("admin", "Admin123!");
        long id = crear(token, "borrar@pixelmeet.cl", false);
        mvc.perform(delete(URL + "/" + id).with(csrf()).header("Authorization", bearer(token)))
                .andExpect(status().isNoContent());
        mvc.perform(get(URL + "/" + id).header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void unaCuentaConActividadNoSeEliminaSoloSeDesactiva() throws Exception {
        // El admin semilla publico los eventos de ejemplo: otro administrador no puede borrarlo.
        String token = login("admin", "Admin123!");
        crear(token, "admin3@pixelmeet.cl", true);
        String tokenAdmin3 = login("admin3@pixelmeet.cl", "Clave1234");
        mvc.perform(delete(URL + "/1").with(csrf()).header("Authorization", bearer(tokenAdmin3)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.campos.usuario").exists());
    }

    @Test
    void usuarioInexistenteDevuelve404() throws Exception {
        String token = login("admin", "Admin123!");
        mvc.perform(get(URL + "/9999").header("Authorization", bearer(token)))
                .andExpect(status().isNotFound());
    }
}
