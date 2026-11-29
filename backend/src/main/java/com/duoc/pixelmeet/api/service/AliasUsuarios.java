package com.duoc.pixelmeet.api.service;

import com.duoc.pixelmeet.api.repository.UsuarioRepository;
import org.springframework.stereotype.Component;

/** Genera un alias (nombre de usuario visible) unico a partir del correo. */
@Component
public class AliasUsuarios {

    private final UsuarioRepository usuarios;

    public AliasUsuarios(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    /** "ana.perez@correo.cl" -> "ana_perez" (o "ana_perez_1" si ya existe). */
    public String disponible(String correo) {
        int arroba = correo.indexOf('@');
        String base = (arroba > 0 ? correo.substring(0, arroba) : correo).replaceAll("[^A-Za-z0-9_]", "_");
        if (base.length() < 3) {
            base = (base + "___").substring(0, 3);
        }
        base = base.length() > 16 ? base.substring(0, 16) : base;
        String alias = base;
        int n = 1;
        while (usuarios.existsByNombreUsuarioIgnoreCase(alias)) {
            alias = base + "_" + n++;
        }
        return alias;
    }
}
