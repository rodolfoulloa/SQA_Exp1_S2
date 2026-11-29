package com.duoc.pixelmeet.web.controller;

import com.duoc.pixelmeet.web.Datos;
import com.duoc.pixelmeet.web.client.ApiDtos.Usuario;
import com.duoc.pixelmeet.web.client.ApiDtos.UsuarioAdminRequest;
import com.duoc.pixelmeet.web.client.ApiException;
import com.duoc.pixelmeet.web.client.PixelMeetApiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** [Privada, solo ADMIN] Pantallas de gestion de usuarios, con la API simulada. */
@SpringBootTest
@AutoConfigureMockMvc
class AdminControllerTest {

    private static final Usuario ADMIN = new Usuario(1L, "admin", "admin@pixelmeet.cl", "Administrador", true,
            List.of("ADMIN", "USER"));
    private static final Usuario GAMER = new Usuario(2L, "gamer1", "gamer1@pixelmeet.cl", "Camila Rojas", true,
            List.of("USER"));

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PixelMeetApiClient api;

    @BeforeEach
    void apiSimulada() {
        when(api.usuarios(anyString())).thenReturn(List.of(ADMIN, GAMER));
        when(api.usuario(eq(1L), anyString())).thenReturn(ADMIN);
        when(api.usuario(eq(2L), anyString())).thenReturn(GAMER);
    }

    @Test
    void listadoMuestraAccionesYNoPermiteEliminarLaPropiaCuenta() throws Exception {
        mvc.perform(get("/admin/usuarios").with(authentication(Datos.admin())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nuevo usuario")))
                .andExpect(content().string(containsString("/admin/usuarios/2/eliminar")))
                .andExpect(content().string(not(containsString("/admin/usuarios/1/eliminar"))))
                .andExpect(content().string(containsString("Tu cuenta")));
    }

    @Test
    void unUsuarioNormalNoEntraALaGestion() throws Exception {
        mvc.perform(get("/admin/usuarios/nuevo").with(authentication(Datos.gamer())))
                .andExpect(status().isForbidden());
        mvc.perform(post("/admin/usuarios/2/eliminar").with(csrf()).with(authentication(Datos.gamer())))
                .andExpect(status().isForbidden());
        verify(api, never()).eliminarUsuario(anyLong(), anyString());
    }

    @Test
    void formularioNuevoSeMuestraVacio() throws Exception {
        mvc.perform(get("/admin/usuarios/nuevo").with(authentication(Datos.admin())))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-usuario-form"))
                .andExpect(content().string(containsString("Crear usuario")));
    }

    @Test
    void creaUnUsuarioYVuelveAlListado() throws Exception {
        when(api.crearUsuario(any(), anyString())).thenReturn(
                new Usuario(9L, "nuevo@pixelmeet.cl", "nuevo@pixelmeet.cl", "Nuevo", true, List.of("USER")));
        mvc.perform(post("/admin/usuarios").with(csrf()).with(authentication(Datos.admin()))
                        .param("nombre", "Nuevo").param("correo", "nuevo@pixelmeet.cl")
                        .param("password", "Clave1234").param("confirmarPassword", "Clave1234")
                        .param("admin", "true").param("activo", "true"))
                .andExpect(redirectedUrl("/admin/usuarios"))
                .andExpect(flash().attribute("mensaje", containsString("nuevo@pixelmeet.cl")));
        verify(api).crearUsuario(new UsuarioAdminRequest("Nuevo", "nuevo@pixelmeet.cl", "Clave1234", true, true),
                Datos.TOKEN_ADMIN);
    }

    @Test
    void crearSinContrasenaOConConfirmacionDistintaNoLlamaALaApi() throws Exception {
        mvc.perform(post("/admin/usuarios").with(csrf()).with(authentication(Datos.admin()))
                        .param("nombre", "Nuevo").param("correo", "nuevo@pixelmeet.cl")
                        .param("password", "").param("confirmarPassword", ""))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("usuarioForm", "password"));
        mvc.perform(post("/admin/usuarios").with(csrf()).with(authentication(Datos.admin()))
                        .param("nombre", "Nuevo").param("correo", "nuevo@pixelmeet.cl")
                        .param("password", "Clave1234").param("confirmarPassword", "Otra1234"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("usuarioForm", "confirmarPassword"));
        verify(api, never()).crearUsuario(any(), anyString());
    }

    @Test
    void sinTokenCsrfNoSeCreaNada() throws Exception {
        mvc.perform(post("/admin/usuarios").with(authentication(Datos.admin()))
                        .param("nombre", "Nuevo").param("correo", "nuevo@pixelmeet.cl"))
                .andExpect(status().isForbidden());
        verify(api, never()).crearUsuario(any(), anyString());
    }

    @Test
    void elCorreoDuplicadoQueInformaLaApiSeMuestraEnElCampo() throws Exception {
        when(api.crearUsuario(any(), anyString())).thenThrow(new ApiException(ApiException.Tipo.VALIDACION,
                "Conflict", Map.of("correo", "El correo ya está registrado")));
        mvc.perform(post("/admin/usuarios").with(csrf()).with(authentication(Datos.admin()))
                        .param("nombre", "Copia").param("correo", "gamer1@pixelmeet.cl")
                        .param("password", "Clave1234").param("confirmarPassword", "Clave1234"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("usuarioForm", "correo"))
                .andExpect(content().string(containsString("El correo ya está registrado")));
    }

    @Test
    void editarCargaLosDatosYAvisaCuandoEsLaPropiaCuenta() throws Exception {
        mvc.perform(get("/admin/usuarios/1/editar").with(authentication(Datos.admin())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("admin@pixelmeet.cl")))
                .andExpect(content().string(containsString("no puedes quitarte el rol de administrador")));
    }

    @Test
    void guardaLosCambiosDeUnUsuario() throws Exception {
        when(api.actualizarUsuario(eq(2L), any(), anyString())).thenReturn(GAMER);
        mvc.perform(post("/admin/usuarios/2").with(csrf()).with(authentication(Datos.admin()))
                        .param("nombre", "Camila Rojas").param("correo", "gamer1@pixelmeet.cl")
                        .param("password", "").param("confirmarPassword", "").param("activo", "false"))
                .andExpect(redirectedUrl("/admin/usuarios"))
                .andExpect(flash().attribute("mensaje", containsString("gamer1")));
        verify(api).actualizarUsuario(2L,
                new UsuarioAdminRequest("Camila Rojas", "gamer1@pixelmeet.cl", "", false, false), Datos.TOKEN_ADMIN);
    }

    @Test
    void laReglaDeNegocioDeLaApiSeMuestraEnElFormulario() throws Exception {
        when(api.actualizarUsuario(eq(1L), any(), anyString())).thenThrow(new ApiException(
                ApiException.Tipo.VALIDACION, "Datos inválidos",
                Map.of("admin", "No puedes quitarte tu propio rol de administrador")));
        mvc.perform(post("/admin/usuarios/1").with(csrf()).with(authentication(Datos.admin()))
                        .param("nombre", "Administrador").param("correo", "admin@pixelmeet.cl")
                        .param("activo", "true"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("usuarioForm", "admin"));
    }

    @Test
    void eliminarPideConfirmacionYLuegoElimina() throws Exception {
        mvc.perform(get("/admin/usuarios/2/eliminar").with(authentication(Datos.admin())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("no se puede deshacer")));
        mvc.perform(post("/admin/usuarios/2/eliminar").with(csrf()).with(authentication(Datos.admin())))
                .andExpect(redirectedUrl("/admin/usuarios"))
                .andExpect(flash().attribute("mensaje", "Usuario eliminado correctamente"));
        verify(api).eliminarUsuario(2L, Datos.TOKEN_ADMIN);
    }

    @Test
    void siLaCuentaTieneActividadSeExplicaPorQueNoSeElimino() throws Exception {
        doThrow(new ApiException(ApiException.Tipo.VALIDACION, "Conflict",
                Map.of("usuario", "El usuario tiene eventos, contenido o comentarios")))
                .when(api).eliminarUsuario(eq(2L), anyString());
        mvc.perform(post("/admin/usuarios/2/eliminar").with(csrf()).with(authentication(Datos.admin())))
                .andExpect(redirectedUrl("/admin/usuarios"))
                .andExpect(flash().attribute("error", containsString("tiene eventos")));
    }

    @Test
    void editarOtroUsuarioNoLoMarcaComoPropiaCuenta() throws Exception {
        // Act + Assert
        mvc.perform(get("/admin/usuarios/2/editar").with(authentication(Datos.admin())))
                .andExpect(status().isOk())
                .andExpect(model().attribute("esUnoMismo", false))
                .andExpect(model().attribute("usuario", GAMER));
    }

    @Test
    void actualizarConConfirmacionDistintaVuelveAlFormulario() throws Exception {
        // Act
        mvc.perform(post("/admin/usuarios/2").with(csrf()).with(authentication(Datos.admin()))
                        .param("nombre", "Camila Rojas").param("correo", "gamer1@pixelmeet.cl")
                        .param("password", "Clave1234").param("confirmarPassword", "Distinta1"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-usuario-form"))
                .andExpect(model().attributeHasFieldErrors("usuarioForm", "confirmarPassword"))
                .andExpect(model().attribute("usuario", GAMER));

        // Assert
        verify(api, never()).actualizarUsuario(anyLong(), any(), anyString());
    }

    @Test
    void errorDeLaApiSinCampoConocidoSeMuestraComoGlobal() throws Exception {
        // Arrange
        when(api.crearUsuario(any(), anyString())).thenThrow(new ApiException(ApiException.Tipo.VALIDACION,
                "Solicitud inválida", Map.of("rol", "Rol desconocido")));

        // Act + Assert
        mvc.perform(post("/admin/usuarios").with(csrf()).with(authentication(Datos.admin()))
                        .param("nombre", "Nuevo").param("correo", "nuevo@pixelmeet.cl")
                        .param("password", "Clave1234").param("confirmarPassword", "Clave1234"))
                .andExpect(status().isOk())
                .andExpect(model().attributeErrorCount("usuarioForm", 1))
                .andExpect(content().string(containsString("Rol desconocido")));
    }

    @Test
    void errorDeLaApiSinCamposUsaElMensajeGeneral() throws Exception {
        // Arrange
        when(api.actualizarUsuario(eq(2L), any(), anyString())).thenThrow(new ApiException(
                ApiException.Tipo.VALIDACION, "Solicitud inválida", Map.of()));

        // Act + Assert
        mvc.perform(post("/admin/usuarios/2").with(csrf()).with(authentication(Datos.admin()))
                        .param("nombre", "Camila Rojas").param("correo", "gamer1@pixelmeet.cl"))
                .andExpect(status().isOk())
                .andExpect(model().attributeErrorCount("usuarioForm", 1))
                .andExpect(content().string(containsString("Solicitud inválida")));
    }

    @Test
    void errorDeLaApiQueNoEsDeValidacionMuestraLaPaginaDeError() throws Exception {
        // Arrange
        when(api.crearUsuario(any(), anyString())).thenThrow(new ApiException(ApiException.Tipo.NO_DISPONIBLE,
                "Caida", Map.of()));
        doThrow(new ApiException(ApiException.Tipo.PROHIBIDO, "Prohibido", Map.of()))
                .when(api).eliminarUsuario(eq(2L), anyString());

        // Act + Assert
        mvc.perform(post("/admin/usuarios").with(csrf()).with(authentication(Datos.admin()))
                        .param("nombre", "Nuevo").param("correo", "nuevo@pixelmeet.cl")
                        .param("password", "Clave1234").param("confirmarPassword", "Clave1234"))
                .andExpect(status().isServiceUnavailable());
        mvc.perform(post("/admin/usuarios/2/eliminar").with(csrf()).with(authentication(Datos.admin())))
                .andExpect(status().isForbidden())
                .andExpect(view().name("error"));
    }

    @Test
    void eliminarRechazadoSinDetalleUsaElMensajeDeLaApi() throws Exception {
        // Arrange
        doThrow(new ApiException(ApiException.Tipo.VALIDACION, "No se puede eliminar", Map.of()))
                .when(api).eliminarUsuario(eq(2L), anyString());

        // Act + Assert
        mvc.perform(post("/admin/usuarios/2/eliminar").with(csrf()).with(authentication(Datos.admin())))
                .andExpect(redirectedUrl("/admin/usuarios"))
                .andExpect(flash().attribute("error", "No se puede eliminar"));
    }
}
