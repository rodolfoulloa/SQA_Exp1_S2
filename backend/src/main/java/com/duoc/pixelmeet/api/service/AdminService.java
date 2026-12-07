package com.duoc.pixelmeet.api.service;

import com.duoc.pixelmeet.api.dto.UsuarioAdminRequest;
import com.duoc.pixelmeet.api.dto.UsuarioDto;
import com.duoc.pixelmeet.api.exception.ConflictoException;
import com.duoc.pixelmeet.api.exception.RecursoNoEncontradoException;
import com.duoc.pixelmeet.api.exception.ValidacionException;
import com.duoc.pixelmeet.api.model.Rol;
import com.duoc.pixelmeet.api.model.Usuario;
import com.duoc.pixelmeet.api.repository.ComentarioRepository;
import com.duoc.pixelmeet.api.repository.CompartidoRepository;
import com.duoc.pixelmeet.api.repository.EventoRepository;
import com.duoc.pixelmeet.api.repository.MediaEventoRepository;
import com.duoc.pixelmeet.api.repository.ReporteComentarioRepository;
import com.duoc.pixelmeet.api.repository.RolRepository;
import com.duoc.pixelmeet.api.repository.UsuarioRepository;
import com.duoc.pixelmeet.api.repository.ValoracionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * [Solo ADMIN] Gestion de usuarios y administradores del sitio.
 * <p>
 * Reglas de seguridad:
 * <ul>
 *   <li>Un administrador no puede quitarse su propio rol ADMIN, desactivarse ni eliminarse.</li>
 *   <li>Siempre debe quedar al menos un administrador activo.</li>
 *   <li>Las contrasenas se validan y se guardan solo como hash BCrypt.</li>
 *   <li>Una cuenta con actividad (eventos, contenido, comentarios, reportes, valoraciones o compartidos) no se elimina:
 *       se desactiva, para conservar la integridad y la trazabilidad de los datos.</li>
 *   <li>Cada cambio queda registrado en el log con el administrador que lo hizo.</li>
 * </ul>
 */
@Service
public class AdminService {

    private static final Logger log = LoggerFactory.getLogger(AdminService.class);

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final AliasUsuarios alias;
    private final EventoRepository eventos;
    private final ComentarioRepository comentarios;
    private final ValoracionRepository valoraciones;
    private final CompartidoRepository compartidos;
    private final MediaEventoRepository media;
    private final ReporteComentarioRepository reportes;

    public AdminService(UsuarioRepository usuarios, RolRepository roles, PasswordEncoder passwordEncoder,
                        AliasUsuarios alias, EventoRepository eventos, ComentarioRepository comentarios,
                        ValoracionRepository valoraciones, CompartidoRepository compartidos,
                        MediaEventoRepository media, ReporteComentarioRepository reportes) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.alias = alias;
        this.eventos = eventos;
        this.comentarios = comentarios;
        this.valoraciones = valoraciones;
        this.compartidos = compartidos;
        this.media = media;
        this.reportes = reportes;
    }

    @Transactional(readOnly = true)
    public List<UsuarioDto> usuarios() {
        return usuarios.findAll(Sort.by("id")).stream().map(UsuarioDto::desde).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioDto usuario(Long id) {
        return UsuarioDto.desde(buscar(id));
    }

    @Transactional
    public UsuarioDto crear(UsuarioAdminRequest req, String adminActual) {
        if (!req.tienePassword()) {
            throw new ValidacionException("password", "La contraseña es obligatoria");
        }
        String correo = normalizar(req.correo());
        if (usuarios.existsByUsernameIgnoreCaseOrEmailIgnoreCase(correo, correo)) {
            throw new ConflictoException("correo", "El correo ya está registrado");
        }
        Usuario u = new Usuario(correo, correo, passwordEncoder.encode(req.password()), req.nombre().trim(),
                alias.disponible(correo));
        u.setActivo(req.estaActivo());
        asignarRoles(u, req.admin());
        Usuario guardado = usuarios.save(u);
        log.info("Admin '{}' creó el usuario #{} ({}), admin={}", adminActual, guardado.getId(), correo,
                req.admin());
        return UsuarioDto.desde(guardado);
    }

    @Transactional
    public UsuarioDto actualizar(Long id, UsuarioAdminRequest req, String adminActual) {
        Usuario u = buscar(id);
        String correo = normalizar(req.correo());
        usuarios.findFirstByUsernameIgnoreCaseOrEmailIgnoreCase(correo, correo)
                .filter(otro -> !otro.getId().equals(u.getId()))
                .ifPresent(otro -> {
                    throw new ConflictoException("correo", "El correo ya está registrado");
                });

        boolean esUnoMismo = u.getUsername().equalsIgnoreCase(adminActual);
        if (esUnoMismo && !req.admin()) {
            throw new ValidacionException("admin", "No puedes quitarte tu propio rol de administrador");
        }
        if (esUnoMismo && !req.estaActivo()) {
            throw new ValidacionException("activo", "No puedes desactivar tu propia cuenta");
        }
        if (esAdminActivo(u) && (!req.admin() || !req.estaActivo())) {
            exigirOtroAdministrador();
        }

        if (!esUnoMismo && u.getUsername().equalsIgnoreCase(u.getEmail())) {
            // Las cuentas creadas con el correo inician sesion con el: se mantiene sincronizado.
            u.setUsername(correo);
        }
        u.setEmail(correo);
        u.setNombre(req.nombre().trim());
        u.setActivo(req.estaActivo());
        if (req.tienePassword()) {
            u.setPassword(passwordEncoder.encode(req.password()));
        }
        asignarRoles(u, req.admin());
        log.info("Admin '{}' actualizó el usuario #{} (admin={}, activo={}, cambioPassword={})", adminActual,
                u.getId(), req.admin(), req.estaActivo(), req.tienePassword());
        return UsuarioDto.desde(u);
    }

    @Transactional
    public void eliminar(Long id, String adminActual) {
        Usuario u = buscar(id);
        if (u.getUsername().equalsIgnoreCase(adminActual)) {
            throw new ValidacionException("usuario", "No puedes eliminar tu propia cuenta");
        }
        if (esAdminActivo(u)) {
            exigirOtroAdministrador();
        }
        if (tieneActividad(u.getId())) {
            throw new ConflictoException("usuario",
                    "El usuario tiene eventos, contenido o comentarios. Desactívalo en lugar de eliminarlo");
        }
        usuarios.delete(u);
        log.info("Admin '{}' eliminó el usuario #{} ({})", adminActual, u.getId(), u.getUsername());
    }

    private Usuario buscar(Long id) {
        return usuarios.findById(id).orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }

    private void asignarRoles(Usuario u, boolean admin) {
        if (!u.tieneRol(Rol.USER)) {
            u.agregarRol(roles.findByNombre(Rol.USER).orElseThrow());
        }
        if (admin && !u.tieneRol(Rol.ADMIN)) {
            u.agregarRol(roles.findByNombre(Rol.ADMIN).orElseThrow());
        } else if (!admin) {
            u.quitarRol(Rol.ADMIN);
        }
    }

    private static boolean esAdminActivo(Usuario u) {
        return u.isActivo() && u.tieneRol(Rol.ADMIN);
    }

    private void exigirOtroAdministrador() {
        if (usuarios.countByActivoTrueAndRoles_Nombre(Rol.ADMIN) <= 1) {
            throw new ConflictoException("admin", "Debe quedar al menos un administrador activo");
        }
    }

    private boolean tieneActividad(Long usuarioId) {
        return eventos.existsByPublicadoPorId(usuarioId)
                || media.existsBySubidoPorId(usuarioId)
                || comentarios.existsByAutorId(usuarioId)
                || valoraciones.existsByUsuarioId(usuarioId)
                || compartidos.existsByUsuarioId(usuarioId)
                || reportes.existsByUsuarioId(usuarioId);
    }

    private static String normalizar(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }
}
