package com.duoc.pixelmeet.web.form;

import com.duoc.pixelmeet.web.client.ApiDtos.Usuario;
import com.duoc.pixelmeet.web.client.ApiDtos.UsuarioAdminRequest;
import jakarta.validation.constraints.Pattern;

/**
 * [Solo ADMIN] Formulario para crear o editar una cuenta. La API vuelve a validar todo.
 * Nombre, correo y confirmacion vienen de {@link CuentaForm}; aqui la contrasena es opcional al editar:
 * si queda vacia se conserva la actual.
 */
public class UsuarioAdminForm extends CuentaForm {

    @Pattern(regexp = "^$|^(?=.*[A-Za-z])(?=.*\\d).{8,64}$",
             message = "La contraseña debe tener entre 8 y 64 caracteres, con letras y números")
    private String password = "";

    private boolean admin;

    private boolean activo = true;

    public static UsuarioAdminForm desde(Usuario u) {
        UsuarioAdminForm f = new UsuarioAdminForm();
        f.setNombre(u.nombre());
        f.setCorreo(u.email());
        f.admin = u.roles() != null && u.roles().contains("ADMIN");
        f.activo = u.activo();
        return f;
    }

    public UsuarioAdminRequest aRequest() {
        return new UsuarioAdminRequest(getNombre(), getCorreo(), password == null ? "" : password, admin, activo);
    }

    @Override
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public boolean isAdmin() { return admin; }
    public void setAdmin(boolean admin) { this.admin = admin; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
