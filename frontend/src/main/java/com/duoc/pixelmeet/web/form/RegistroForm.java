package com.duoc.pixelmeet.web.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos del formulario de registro (validados con Bean Validation). Nombre, correo y confirmacion vienen de
 * {@link CuentaForm}; aqui la contrasena es obligatoria.
 */
public class RegistroForm extends CuentaForm {

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, max = 64, message = "La contraseña debe tener entre 8 y 64 caracteres")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$",
             message = "La contraseña debe incluir letras y números")
    private String password;

    @Override
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    @Override
    @NotBlank(message = "Confirma tu contraseña")
    public String getConfirmarPassword() { return super.getConfirmarPassword(); }
}
