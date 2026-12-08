package com.duoc.pixelmeet.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * [Solo ADMIN] Datos para crear o editar una cuenta.
 * Al crear, la contrasena es obligatoria; al editar, si viene vacia se conserva la actual.
 * El rol USER se asigna siempre; {@code admin} agrega el rol ADMIN.
 */
public record UsuarioAdminRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(min = 2, max = 60, message = "El nombre debe tener entre 2 y 60 caracteres")
        @Pattern(regexp = "^[\\p{L}\\p{M} .'\\u2019-]+$", message = "El nombre solo puede tener letras y espacios")
        String nombre,

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "Ingresa un correo válido")
        @Size(max = 100, message = "El correo no puede superar 100 caracteres")
        String correo,

        @Pattern(regexp = "^$|^(?=.*[A-Za-z])(?=.*\\d).{8,64}$",
                message = "La contraseña debe tener entre 8 y 64 caracteres, con letras y números")
        String password,

        boolean admin,

        Boolean activo) {

    public boolean tienePassword() {
        return password != null && !password.isEmpty();
    }

    /** Si no se indica, la cuenta queda activa. */
    public boolean estaActivo() {
        return activo == null || activo;
    }
}
