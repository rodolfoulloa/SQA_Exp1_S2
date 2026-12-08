package com.duoc.pixelmeet.web.form;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos comunes de los formularios de cuenta (registro y gestion de usuarios): nombre, correo y confirmacion de la
 * contrasena. Las reglas son las mismas que valida la API, para que el usuario vea el error antes de enviarlo.
 */
public abstract class CuentaForm {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 2, max = 60, message = "El nombre debe tener entre 2 y 60 caracteres")
    // Misma regla que la API. \p{M}: marcas diacriticas combinadas (por ejemplo "e" + dieresis escrita aparte);
    // ’: apostrofo tipografico que insertan los teclados de iOS y Android ("O’Brien").
    @Pattern(regexp = "^[\\p{L}\\p{M} .'\\u2019-]*$", message = "El nombre solo puede tener letras y espacios")
    private String nombre;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Ingresa un correo válido")
    @Size(max = 100, message = "El correo no puede superar 100 caracteres")
    private String correo;

    private String confirmarPassword = "";

    /** La contrasena la define cada formulario, porque sus reglas cambian (obligatoria u opcional). */
    public abstract String getPassword();

    /** true si la contrasena escrita y su confirmacion no coinciden. */
    public boolean confirmacionNoCoincide() {
        String p = getPassword() == null ? "" : getPassword();
        String c = confirmarPassword == null ? "" : confirmarPassword;
        return !p.equals(c);
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getConfirmarPassword() { return confirmarPassword; }
    public void setConfirmarPassword(String confirmarPassword) { this.confirmarPassword = confirmarPassword; }
}
