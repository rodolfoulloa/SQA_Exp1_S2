package com.duoc.pixelmeet.web.form;

import com.duoc.pixelmeet.web.client.ApiDtos.Usuario;
import com.duoc.pixelmeet.web.client.ApiDtos.UsuarioAdminRequest;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * [Solo ADMIN] Formulario para crear o editar una cuenta. La API vuelve a validar todo.
 * La contrasena es opcional al editar: si queda vacia se conserva la actual.
 */
public class UsuarioAdminForm {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 2, max = 60, message = "El nombre debe tener entre 2 y 60 caracteres")
    @Pattern(regexp = "^[\\p{L} .'-]*$", message = "El nombre solo puede tener letras y espacios")
    private String nombre;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "Ingresa un correo válido")
    @Size(max = 100, message = "El correo no puede superar 100 caracteres")
    private String correo;

    @Pattern(regexp = "^$|^(?=.*[A-Za-z])(?=.*\\d).{8,64}$",
             message = "La contraseña debe tener entre 8 y 64 caracteres, con letras y números")
    private String password = "";

    private String confirmarPassword = "";

    private boolean admin;

    private boolean activo = true;

    public static UsuarioAdminForm desde(Usuario u) {
        UsuarioAdminForm f = new UsuarioAdminForm();
        f.nombre = u.nombre();
        f.correo = u.email();
        f.admin = u.roles() != null && u.roles().contains("ADMIN");
        f.activo = u.activo();
        return f;
    }

    public UsuarioAdminRequest aRequest() {
        return new UsuarioAdminRequest(nombre, correo, password == null ? "" : password, admin, activo);
    }

    /** true si se escribio una contrasena y su confirmacion no coincide. */
    public boolean confirmacionNoCoincide() {
        String p = password == null ? "" : password;
        String c = confirmarPassword == null ? "" : confirmarPassword;
        return !p.equals(c);
    }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getConfirmarPassword() { return confirmarPassword; }
    public void setConfirmarPassword(String confirmarPassword) { this.confirmarPassword = confirmarPassword; }

    public boolean isAdmin() { return admin; }
    public void setAdmin(boolean admin) { this.admin = admin; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
