package com.duoc.pixelmeet.api.controller;

import com.duoc.pixelmeet.api.dto.ModeracionDtos.ComentarioModeracionDto;
import com.duoc.pixelmeet.api.dto.ModeracionDtos.DecisionRequest;
import com.duoc.pixelmeet.api.dto.ModeracionDtos.PanelModeracionDto;
import com.duoc.pixelmeet.api.model.EstadoComentario;
import com.duoc.pixelmeet.api.service.ModeracionService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * [Privada, solo ADMIN] Moderacion de comentarios.
 * SecurityConfig exige el rol ADMIN en /api/admin/** y las decisiones llevan token CSRF.
 */
@RestController
@RequestMapping("/api/admin/comentarios")
public class ModeracionController {

    private final ModeracionService moderacion;

    public ModeracionController(ModeracionService moderacion) {
        this.moderacion = moderacion;
    }

    /** Comentarios de un estado (por defecto, los que esperan revision). */
    @GetMapping
    public PanelModeracionDto panel(@RequestParam(defaultValue = "EN_REVISION") EstadoComentario estado) {
        return moderacion.panel(estado);
    }

    @PostMapping("/{id}/aprobar")
    public ComentarioModeracionDto aprobar(@PathVariable Long id, @Valid @RequestBody(required = false) DecisionRequest req,
                                           Authentication auth) {
        return moderacion.aprobar(id, auth.getName(), req == null ? null : req.motivo());
    }

    @PostMapping("/{id}/rechazar")
    public ComentarioModeracionDto rechazar(@PathVariable Long id, @Valid @RequestBody(required = false) DecisionRequest req,
                                            Authentication auth) {
        return moderacion.rechazar(id, auth.getName(), req == null ? null : req.motivo());
    }
}
