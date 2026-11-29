package com.duoc.pixelmeet.api.controller;

import com.duoc.pixelmeet.api.dto.UsuarioAdminRequest;
import com.duoc.pixelmeet.api.dto.UsuarioDto;
import com.duoc.pixelmeet.api.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * [Privada, solo ADMIN] Gestion de usuarios y administradores del sitio.
 * SecurityConfig exige el rol ADMIN en /api/admin/** y las operaciones que modifican datos llevan token CSRF.
 */
@RestController
@RequestMapping("/api/admin/usuarios")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping
    public List<UsuarioDto> usuarios() {
        return adminService.usuarios();
    }

    @GetMapping("/{id}")
    public UsuarioDto usuario(@PathVariable Long id) {
        return adminService.usuario(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto crear(@Valid @RequestBody UsuarioAdminRequest req, Authentication auth) {
        return adminService.crear(req, auth.getName());
    }

    @PutMapping("/{id}")
    public UsuarioDto actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioAdminRequest req,
                                 Authentication auth) {
        return adminService.actualizar(id, req, auth.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, Authentication auth) {
        adminService.eliminar(id, auth.getName());
    }
}
