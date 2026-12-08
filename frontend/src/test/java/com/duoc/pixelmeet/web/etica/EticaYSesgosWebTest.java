package com.duoc.pixelmeet.web.etica;

import com.duoc.pixelmeet.web.Datos;
import com.duoc.pixelmeet.web.client.ApiDtos.ComentarioModeracion;
import com.duoc.pixelmeet.web.client.ApiDtos.LoginResponse;
import com.duoc.pixelmeet.web.client.ApiDtos.RegistroRequest;
import com.duoc.pixelmeet.web.client.ApiDtos.Usuario;
import com.duoc.pixelmeet.web.client.ApiDtos.UsuarioAdminRequest;
import com.duoc.pixelmeet.web.client.ApiException;
import com.duoc.pixelmeet.web.client.PixelMeetApiClient;
import com.duoc.pixelmeet.web.security.ApiUser;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Valida la ausencia de sesgos y las salvaguardas eticas de la capa web (nombres, XSS, transparencia, privacidad). */
@SpringBootTest
@AutoConfigureMockMvc
class EticaYSesgosWebTest {

    private static final String JWT_SECRETO = "jwt.secreto.que.nunca.sale.del.servidor";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PixelMeetApiClient api;

    @BeforeEach
    void apiSimulada() {
        when(api.home()).thenReturn(Datos.home());
        when(api.detalle(anyLong(), anyString())).thenReturn(Datos.detalle(1, "Copa Andina de Valorant"));
        when(api.comunidad(anyLong(), anyString())).thenReturn(Datos.comunidad(false));
        when(api.perfil(anyString())).thenReturn(Datos.perfil("gamer1"));
        when(api.usuarios(anyString())).thenReturn(List.of());
        when(api.panelModeracion(anyString(), anyString())).thenReturn(Datos.panel("EN_REVISION", List.of()));
    }

    // ---------------- No discriminacion por nombre ----------------

    // Principio: no discriminacion. Nombres con tildes, enie, dieresis, guiones, apostrofos o de pueblos
    // originarios se aceptan en el registro y llegan a la API exactamente como la persona los escribio.
    @ParameterizedTest
    @ValueSource(strings = {"María José Ñúñez", "Nahuel Huenchumil", "Zoë Müller", "José-Luis D'Ávila",
            "Seo-yeon O'Brien", "Nguyễn Văn An",
            // Acentos escritos como marca combinada aparte (forma NFD), como los generan algunos sistemas.
            "Zoe\u0308 Mu\u0308ller", "Seo-yeon O\u2019Brien"})
    void registroAceptaNombresDeDistintasCulturasSinAlterarlos(String nombre) throws Exception {
        // Act
        mvc.perform(post("/registro").with(csrf())
                        .param("nombre", nombre).param("correo", "persona@pixelmeet.cl")
                        .param("password", "Clave1234").param("confirmarPassword", "Clave1234"))
                .andExpect(redirectedUrl("/login?registrado"));

        // Assert
        ArgumentCaptor<RegistroRequest> captor = ArgumentCaptor.forClass(RegistroRequest.class);
        verify(api).registrar(captor.capture());
        assertThat(captor.getValue().nombre()).isEqualTo(nombre);
    }

    // Principio: no discriminacion. El formulario de administracion aplica las mismas reglas de nombre que el
    // registro: un ADMIN puede crear cuentas con nombres de cualquier cultura sin que se modifiquen.
    @ParameterizedTest
    @ValueSource(strings = {"María José Ñúñez", "Nahuel Huenchumil", "Zoë Müller", "José-Luis D'Ávila",
            "Seo-yeon O'Brien", "Nguyễn Văn An",
            // Acentos escritos como marca combinada aparte (forma NFD), como los generan algunos sistemas.
            "Zoe\u0308 Mu\u0308ller", "Seo-yeon O\u2019Brien"})
    void adminCreaCuentasConNombresDeDistintasCulturasSinAlterarlos(String nombre) throws Exception {
        // Arrange
        when(api.crearUsuario(any(), anyString())).thenReturn(new Usuario(10L, "persona", "persona@pixelmeet.cl",
                nombre, true, List.of("USER")));

        // Act
        mvc.perform(post("/admin/usuarios").with(csrf()).with(authentication(Datos.admin()))
                        .param("nombre", nombre).param("correo", "persona@pixelmeet.cl")
                        .param("password", "Clave1234").param("confirmarPassword", "Clave1234")
                        .param("activo", "true"))
                .andExpect(redirectedUrl("/admin/usuarios"));

        // Assert
        ArgumentCaptor<UsuarioAdminRequest> captor = ArgumentCaptor.forClass(UsuarioAdminRequest.class);
        verify(api).crearUsuario(captor.capture(), eq(Datos.TOKEN_ADMIN));
        assertThat(captor.getValue().nombre()).isEqualTo(nombre);
    }

    // ---------------- Respeto y seguridad (XSS) ----------------

    // Principio: respeto y seguridad de la comunidad. El texto que escriben los usuarios (comentario, alias y
    // nombre del evento) se muestra escapado en el detalle: nadie puede inyectar codigo a otros visitantes.
    @Test
    void detalleEscapaElContenidoGeneradoPorUsuarios() throws Exception {
        // Arrange
        when(api.detalle(anyLong(), anyString())).thenReturn(Datos.detalle(1, "<svg onload=alert(1)>Copa"));
        when(api.comunidad(anyLong(), anyString())).thenReturn(Datos.comunidad(false, List.of(
                Datos.comentario(3L, "<script>alert('alias')</script>", "<img src=x onerror=alert(2)>", "PUBLICADO",
                        false, true))));

        // Act + Assert
        mvc.perform(get("/eventos/1").with(authentication(Datos.gamer())))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        not(containsString("<svg onload")),
                        not(containsString("<script>alert('alias')")),
                        not(containsString("<img src=x onerror")),
                        containsString("&lt;svg onload=alert(1)&gt;Copa"),
                        containsString("&lt;script&gt;alert(&#39;alias&#39;)&lt;/script&gt;"),
                        containsString("&lt;img src=x onerror=alert(2)&gt;"))));
    }

    // Principio: respeto y seguridad tambien para quien modera. El panel de moderacion muestra justamente el
    // contenido sospechoso, por eso debe escaparlo (texto, alias, cuenta, evento y motivo de la decision).
    @Test
    void panelDeModeracionEscapaElContenidoGeneradoPorUsuarios() throws Exception {
        // Arrange
        ComentarioModeracion c = new ComentarioModeracion(5L, 1L, "<svg onload=alert(3)>", "<b>alias</b>",
                "<i>cuenta</i>", "<script>alert('t')</script>", LocalDateTime.of(2026, 11, 20, 11, 0),
                "RECHAZADO", null, 0, List.of(), "admin", LocalDateTime.of(2026, 11, 21, 9, 0),
                "<a href=javascript:alert(4)>x</a>");
        when(api.panelModeracion(eq("RECHAZADO"), anyString())).thenReturn(Datos.panel("RECHAZADO", List.of(c)));

        // Act + Assert
        mvc.perform(get("/admin/comentarios").param("estado", "RECHAZADO").with(authentication(Datos.admin())))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        not(containsString("<script>alert('t')")),
                        not(containsString("<svg onload")),
                        not(containsString("<b>alias</b>")),
                        not(containsString("<i>cuenta</i>")),
                        not(containsString("<a href=javascript")),
                        containsString("&lt;script&gt;alert(&#39;t&#39;)&lt;/script&gt;"),
                        containsString("&lt;svg onload=alert(3)&gt;"),
                        containsString("&lt;b&gt;alias&lt;/b&gt;"),
                        containsString("&lt;i&gt;cuenta&lt;/i&gt;"),
                        containsString("&lt;a href=javascript:alert(4)&gt;x&lt;/a&gt;"))));
    }

    // ---------------- Transparencia ----------------

    // Principio: transparencia. Si el filtro automatico retiene un comentario, su autor recibe una explicacion
    // de por que y de que pasara despues, en lugar de que el comentario desaparezca sin aviso.
    @Test
    void autorRecibeExplicacionCuandoSuComentarioQuedaEnRevision() throws Exception {
        // Arrange
        when(api.comentar(eq(1L), anyString(), eq(Datos.TOKEN_GAMER)))
                .thenReturn(Datos.comentario(6L, "camirojas", "texto dudoso", "EN_REVISION", true, false));

        // Act + Assert
        mvc.perform(post("/eventos/1/comentarios").with(csrf()).with(authentication(Datos.gamer()))
                        .param("texto", "texto dudoso"))
                .andExpect(redirectedUrl("/eventos/1#comentarios"))
                .andExpect(flash().attribute("mensaje", allOf(
                        containsString("quedó en revisión"),
                        containsString("lenguaje ofensivo o contenido ilegal"),
                        containsString("Un administrador lo revisará"))));
    }

    // Principio: transparencia. El autor sigue viendo su propio comentario retenido, marcado "En revision" y con
    // la explicacion de quien puede verlo; no se le oculta en silencio.
    @Test
    void autorVeSuComentarioRetenidoConLaInsigniaEnRevision() throws Exception {
        // Arrange
        when(api.comunidad(anyLong(), anyString())).thenReturn(Datos.comunidad(false, List.of(
                Datos.comentario(6L, "camirojas", "Mi opinión sincera del torneo", "EN_REVISION", true, false))));

        // Act + Assert
        mvc.perform(get("/eventos/1").with(authentication(Datos.gamer())))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Mi opinión sincera del torneo"),
                        containsString("En revisión"),
                        containsString("Solo tú lo ves hasta que un administrador lo revise."))));
    }

    // Principio: transparencia y rendicion de cuentas en la moderacion. El panel muestra por que se retuvo el
    // comentario (filtro y reportes) y quien tomo la decision, cuando y con que motivo.
    @Test
    void panelDeModeracionMuestraElMotivoYQuienDecidio() throws Exception {
        // Arrange
        ComentarioModeracion c = new ComentarioModeracion(5L, 1L, "Copa Andina de Valorant", "diegomz", "gamer2",
                "texto retenido", LocalDateTime.of(2026, 11, 20, 11, 0), "RECHAZADO", "Posible lenguaje ofensivo",
                2, List.of("OFENSIVO", "SPAM"), "admin", LocalDateTime.of(2026, 11, 21, 9, 30),
                "Insulta a otro jugador");
        when(api.panelModeracion(eq("RECHAZADO"), anyString())).thenReturn(Datos.panel("RECHAZADO", List.of(c)));

        // Act + Assert
        mvc.perform(get("/admin/comentarios").param("estado", "RECHAZADO").with(authentication(Datos.admin())))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Posible lenguaje ofensivo"),
                        containsString("2 reportes"),
                        containsString("OFENSIVO, SPAM"),
                        containsString("Decidido por"),
                        containsString(">admin<"),
                        containsString("21/11/2026 09:30"),
                        containsString("Insulta a otro jugador"))));
    }

    // ---------------- Privacidad ----------------

    // Principio: privacidad (no enumeracion de usuarios). Un usuario inexistente, una contrasena incorrecta o
    // datos incompletos producen exactamente la misma respuesta: no se puede averiguar que cuentas existen.
    @Test
    void loginFallidoDaLaMismaRespuestaExistaONoElUsuario() throws Exception {
        // Arrange
        List<String> destinos = new ArrayList<>();
        when(api.login(eq("no-existe"), anyString())).thenThrow(new ApiException(ApiException.Tipo.NO_AUTENTICADO,
                "El usuario no-existe no está registrado", Map.of()));
        when(api.login(eq("gamer1"), anyString())).thenThrow(new ApiException(ApiException.Tipo.NO_AUTENTICADO,
                "La contraseña de gamer1 es incorrecta", Map.of()));
        when(api.login(eq("vacio"), anyString())).thenThrow(new ApiException(ApiException.Tipo.VALIDACION,
                "La contraseña no cumple el formato", Map.of("password", "formato")));

        // Act
        for (String usuario : List.of("no-existe", "gamer1", "vacio")) {
            MvcResult r = mvc.perform(formLogin().user(usuario).password("Clave1234"))
                    .andExpect(unauthenticated()).andReturn();
            destinos.add(r.getResponse().getRedirectedUrl());
        }
        MvcResult sinClave = mvc.perform(formLogin().user("gamer1").password(""))
                .andExpect(unauthenticated()).andReturn();
        destinos.add(sinClave.getResponse().getRedirectedUrl());

        // Assert
        assertThat(destinos).containsOnly("/login?error");
        mvc.perform(get("/login").param("error", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(allOf(
                        containsString("Usuario o contraseña incorrectos."),
                        not(containsString("no está registrado")),
                        not(containsString("es incorrecta")),
                        not(containsString("no-existe")))));
    }

    // Principio: privacidad y seguridad de la sesion. El JWT que entrega la API se guarda solo en la sesion del
    // servidor: no aparece en cookies, cabeceras, la redireccion ni el HTML que recibe el navegador.
    @Test
    void elJwtNuncaSeEnviaAlNavegador() throws Exception {
        // Arrange
        when(api.login("gamer1", "Clave1234")).thenReturn(new LoginResponse(JWT_SECRETO, "Bearer",
                Instant.now().plusSeconds(3600), "gamer1", "Camila Rojas", List.of("USER")));

        // Act
        MvcResult login = mvc.perform(formLogin().user("gamer1").password("Clave1234"))
                .andExpect(authenticated().withUsername("gamer1"))
                .andExpect(redirectedUrl("/home"))
                .andReturn();
        MockHttpSession sesion = (MockHttpSession) login.getRequest().getSession(false);
        MockHttpServletResponse home = mvc.perform(get("/home").session(sesion)).andReturn().getResponse();
        MockHttpServletResponse perfil = mvc.perform(get("/perfil").session(sesion)).andReturn().getResponse();

        // Assert
        for (MockHttpServletResponse respuesta : List.of(login.getResponse(), home, perfil)) {
            assertThat(respuesta.getContentAsString()).doesNotContain(JWT_SECRETO);
            assertThat(respuesta.getCookies()).extracting(Cookie::getValue)
                    .noneMatch(valor -> valor.contains(JWT_SECRETO));
            for (String cabecera : respuesta.getHeaderNames()) {
                assertThat(respuesta.getHeaders(cabecera)).noneMatch(valor -> valor.contains(JWT_SECRETO));
            }
        }
        assertThat(home.getStatus()).isEqualTo(200);
        assertThat(perfil.getStatus()).isEqualTo(200);
        SecurityContext contexto = (SecurityContext) sesion.getAttribute(
                HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        Authentication auth = contexto.getAuthentication();
        assertThat(((ApiUser) auth.getPrincipal()).token()).isEqualTo(JWT_SECRETO);
        assertThat(auth.getCredentials()).isNull();
        verify(api).perfil(JWT_SECRETO);
    }

    // ---------------- Igualdad de trato ----------------

    // Principio: igualdad de trato. Un USER y un ADMIN ven exactamente el mismo formulario para reportar el
    // comentario de otra persona: el rol no da mas ni menos voz en la comunidad.
    @Test
    void userYAdminVenElMismoFormularioDeReporte() throws Exception {
        // Act
        String comoUser = mvc.perform(get("/eventos/1").with(authentication(Datos.gamer())))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String comoAdmin = mvc.perform(get("/eventos/1").with(authentication(Datos.admin())))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        // Assert
        String reporteUser = formularioDeReporte(comoUser);
        assertThat(reporteUser).contains("/eventos/1/comentarios/3/reportar", "name=\"motivo\"", "Enviar reporte");
        assertThat(formularioDeReporte(comoAdmin)).isEqualTo(reporteUser);
    }

    // Principio: igualdad de trato con limites claros. Las paginas de administracion solo las alcanza el rol
    // ADMIN; un USER recibe 403 y la API nunca se consulta en su nombre.
    @ParameterizedTest
    @ValueSource(strings = {"/admin/usuarios", "/admin/usuarios/nuevo", "/admin/comentarios"})
    void soloAdminAlcanzaLasPaginasDeAdministracion(String ruta) throws Exception {
        // Act + Assert
        mvc.perform(get(ruta).with(authentication(Datos.gamer()))).andExpect(status().isForbidden());
        verify(api, never()).usuarios(anyString());
        verify(api, never()).panelModeracion(anyString(), anyString());

        mvc.perform(get(ruta).with(authentication(Datos.admin()))).andExpect(status().isOk());
    }

    /** Bloque "Reportar" del primer comentario, sin el token CSRF (que cambia en cada respuesta). */
    private static String formularioDeReporte(String html) {
        int inicio = html.indexOf("<details");
        int fin = html.indexOf("</details>", inicio);
        assertThat(inicio).as("la pagina debe ofrecer reportar el comentario").isNotNegative();
        return html.substring(inicio, fin).replaceAll("<input type=\"hidden\" name=\"_csrf\" value=\"[^\"]*\"\\s*/?>",
                "");
    }
}
