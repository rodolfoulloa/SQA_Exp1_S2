package com.duoc.pixelmeet.web.controller;

import com.duoc.pixelmeet.web.client.ApiException;
import com.duoc.pixelmeet.web.client.PixelMeetApiClient;
import com.duoc.pixelmeet.web.security.SesionUsuario;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

/**
 * [Privada, solo ADMIN] Panel de moderacion de comentarios: revisar los que el filtro automatico o los reportes
 * dejaron en revision, aprobarlos o rechazarlos. SecurityConfig exige el rol ADMIN en /admin/** y la API lo
 * vuelve a exigir; las decisiones llevan token CSRF.
 */
@Controller
@RequestMapping("/admin/comentarios")
public class ModeracionController {

    /** Estados que se pueden consultar, con el nombre de su pestana. */
    static final Map<String, String> ESTADOS = Map.of(
            "EN_REVISION", "En revisión", "PUBLICADO", "Publicados", "RECHAZADO", "Rechazados");
    private static final String REDIRECT = "redirect:/admin/comentarios?estado=";

    private final PixelMeetApiClient api;

    public ModeracionController(PixelMeetApiClient api) {
        this.api = api;
    }

    @GetMapping
    public String panel(@RequestParam(defaultValue = "EN_REVISION") String estado, Model model) {
        String valido = ESTADOS.containsKey(estado) ? estado : "EN_REVISION";
        model.addAttribute("panel", api.panelModeracion(valido, SesionUsuario.token()));
        model.addAttribute("estado", valido);
        return "admin-comentarios";
    }

    @PostMapping("/{id}/aprobar")
    public String aprobar(@PathVariable long id, @RequestParam(defaultValue = "EN_REVISION") String volver,
                          @RequestParam(required = false) String motivo, RedirectAttributes redirect) {
        try {
            api.aprobarComentario(id, motivo, SesionUsuario.token());
            redirect.addFlashAttribute("mensaje", "Comentario #" + id + " aprobado y publicado");
        } catch (ApiException ex) {
            error(ex, redirect);
        }
        return REDIRECT + volverA(volver);
    }

    @PostMapping("/{id}/rechazar")
    public String rechazar(@PathVariable long id, @RequestParam(defaultValue = "EN_REVISION") String volver,
                           @RequestParam(required = false) String motivo, RedirectAttributes redirect) {
        try {
            api.rechazarComentario(id, motivo, SesionUsuario.token());
            redirect.addFlashAttribute("mensaje", "Comentario #" + id + " rechazado: ya no se muestra en el sitio");
        } catch (ApiException ex) {
            error(ex, redirect);
        }
        return REDIRECT + volverA(volver);
    }

    private static String volverA(String estado) {
        return ESTADOS.containsKey(estado) ? estado : "EN_REVISION";
    }

    private static void error(ApiException ex, RedirectAttributes redirect) {
        if (ex.getTipo() != ApiException.Tipo.VALIDACION && ex.getTipo() != ApiException.Tipo.NO_ENCONTRADO) {
            throw ex;
        }
        String detalle = ex.getCampos().isEmpty() ? ex.getMessage() : String.join(" · ", ex.getCampos().values());
        redirect.addFlashAttribute("error", detalle);
    }
}
