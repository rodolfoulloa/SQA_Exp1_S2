package com.duoc.pixelmeet.web.controller;

import com.duoc.pixelmeet.web.client.ApiDtos.Usuario;
import com.duoc.pixelmeet.web.client.ApiException;
import com.duoc.pixelmeet.web.client.PixelMeetApiClient;
import com.duoc.pixelmeet.web.form.UsuarioAdminForm;
import com.duoc.pixelmeet.web.security.SesionUsuario;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;

/**
 * [Privada, solo ADMIN] Gestion de usuarios y administradores del sitio.
 * SecurityConfig exige el rol ADMIN en /admin/** y la API lo vuelve a exigir en cada llamada.
 * Los formularios llevan token CSRF; la eliminacion pide confirmacion en una pagina aparte
 * (la politica CSP del sitio no permite JavaScript en linea).
 */
@Controller
@RequestMapping("/admin/usuarios")
public class AdminController {

    private static final Set<String> CAMPOS = Set.of("nombre", "correo", "password", "admin", "activo");
    private static final String VISTA_FORM = "admin-usuario-form";
    private static final String REDIRECT_LISTA = "redirect:/admin/usuarios";

    private final PixelMeetApiClient api;

    public AdminController(PixelMeetApiClient api) {
        this.api = api;
    }

    @GetMapping
    public String usuarios(Model model) {
        model.addAttribute("usuarios", api.usuarios(SesionUsuario.token()));
        model.addAttribute("yo", SesionUsuario.actual().username());
        return "admin-usuarios";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("usuarioForm", new UsuarioAdminForm());
        return formulario(model, null);
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute("usuarioForm") UsuarioAdminForm form, BindingResult result,
                        Model model, RedirectAttributes redirect) {
        if (form.getPassword() == null || form.getPassword().isEmpty()) {
            result.rejectValue("password", "requerido", "La contraseña es obligatoria");
        }
        validarConfirmacion(form, result);
        if (!result.hasErrors()) {
            try {
                Usuario creado = api.crearUsuario(form.aRequest(), SesionUsuario.token());
                redirect.addFlashAttribute("mensaje", "Usuario " + creado.username() + " creado correctamente");
                return REDIRECT_LISTA;
            } catch (ApiException ex) {
                aplicarErrores(ex, result);
            }
        }
        return formulario(model, null);
    }

    @GetMapping("/{id}/editar")
    public String editar(@PathVariable long id, Model model) {
        Usuario u = api.usuario(id, SesionUsuario.token());
        model.addAttribute("usuarioForm", UsuarioAdminForm.desde(u));
        return formulario(model, u);
    }

    @PostMapping("/{id}")
    public String actualizar(@PathVariable long id, @Valid @ModelAttribute("usuarioForm") UsuarioAdminForm form,
                             BindingResult result, Model model, RedirectAttributes redirect) {
        String token = SesionUsuario.token();
        validarConfirmacion(form, result);
        if (!result.hasErrors()) {
            try {
                Usuario u = api.actualizarUsuario(id, form.aRequest(), token);
                redirect.addFlashAttribute("mensaje", "Usuario " + u.username() + " actualizado correctamente");
                return REDIRECT_LISTA;
            } catch (ApiException ex) {
                aplicarErrores(ex, result);
            }
        }
        return formulario(model, api.usuario(id, token));
    }

    @GetMapping("/{id}/eliminar")
    public String confirmarEliminar(@PathVariable long id, Model model) {
        model.addAttribute("usuario", api.usuario(id, SesionUsuario.token()));
        return "admin-usuario-eliminar";
    }

    @PostMapping("/{id}/eliminar")
    public String eliminar(@PathVariable long id, RedirectAttributes redirect) {
        try {
            api.eliminarUsuario(id, SesionUsuario.token());
            redirect.addFlashAttribute("mensaje", "Usuario eliminado correctamente");
        } catch (ApiException ex) {
            if (ex.getTipo() != ApiException.Tipo.VALIDACION) {
                throw ex;
            }
            String motivo = ex.getCampos().values().stream().findFirst().orElse(ex.getMessage());
            redirect.addFlashAttribute("error", motivo);
        }
        return REDIRECT_LISTA;
    }

    private String formulario(Model model, Usuario usuario) {
        model.addAttribute("usuario", usuario);
        model.addAttribute("esUnoMismo",
                usuario != null && usuario.username().equalsIgnoreCase(SesionUsuario.actual().username()));
        return VISTA_FORM;
    }

    private static void validarConfirmacion(UsuarioAdminForm form, BindingResult result) {
        if (form.confirmacionNoCoincide()) {
            result.rejectValue("confirmarPassword", "noCoincide", "Las contraseñas no coinciden");
        }
    }

    /** Muestra en el formulario los errores de validacion que devuelve la API (400 o 409). */
    private static void aplicarErrores(ApiException ex, BindingResult result) {
        if (ex.getTipo() != ApiException.Tipo.VALIDACION) {
            throw ex;
        }
        ex.getCampos().forEach((campo, msg) -> {
            if (CAMPOS.contains(campo)) {
                result.rejectValue(campo, "api", msg);
            } else {
                result.reject("api", msg);
            }
        });
        if (!result.hasErrors()) {
            result.reject("api", ex.getMessage());
        }
    }
}
