package com.duoc.pixelmeet.web;

import com.duoc.pixelmeet.web.client.ApiDtos.Banner;
import com.duoc.pixelmeet.web.client.ApiDtos.Comentario;
import com.duoc.pixelmeet.web.client.ApiDtos.ComentarioModeracion;
import com.duoc.pixelmeet.web.client.ApiDtos.Compartido;
import com.duoc.pixelmeet.web.client.ApiDtos.Comunidad;
import com.duoc.pixelmeet.web.client.ApiDtos.Media;
import com.duoc.pixelmeet.web.client.ApiDtos.Valoracion;
import com.duoc.pixelmeet.web.client.ApiDtos.EventoDetalle;
import com.duoc.pixelmeet.web.client.ApiDtos.EventoResumen;
import com.duoc.pixelmeet.web.client.ApiDtos.Filtros;
import com.duoc.pixelmeet.web.client.ApiDtos.Home;
import com.duoc.pixelmeet.web.client.ApiDtos.PanelModeracion;
import com.duoc.pixelmeet.web.client.ApiDtos.Perfil;
import com.duoc.pixelmeet.web.security.ApiUser;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Datos de prueba que simulan las respuestas de la API. */
public final class Datos {

    public static final String TOKEN_GAMER = "token.gamer.firmado";
    public static final String TOKEN_ADMIN = "token.admin.firmado";

    private Datos() {
    }

    public static EventoResumen resumen(long id, String nombre) {
        return new EventoResumen(id, nombre, "Valorant", "Torneo", "PRESENCIAL", "Chile", "Santiago",
                LocalDateTime.of(2026, 11, 21, 10, 0), "Resumen del evento", "$20.000", 100, true,
                "valorant-1.svg");
    }

    public static EventoDetalle detalle(long id, String nombre) {
        return new EventoDetalle(id, nombre, "Valorant", "Torneo", "PRESENCIAL", "Chile", "Santiago",
                LocalDateTime.of(2026, 11, 21, 10, 0), "Resumen", "Descripción completa del evento",
                "Movistar Arena", null, "Andes Esports", "Equipos de 5 jugadores", "Inscripción en línea",
                "$20.000", 32, 1840, true, List.of("valorant-1.svg", "valorant-2.svg"));
    }

    public static Home home() {
        return new Home(List.of(resumen(1, "Copa Andina de Valorant")),
                List.of(resumen(2, "GamerFest Lima")),
                List.of(new Banner(1L, "NeoKeys", "Teclados con descuento", "Ver", "banner-neokeys.svg")),
                List.of(new Compartido(1L, "Copa Andina de Valorant", "diegomz", "avatar-3",
                        "<script>alert('xss')</script> ¡Vamos!", LocalDateTime.of(2026, 11, 20, 18, 0))));
    }

    public static Comunidad comunidad(boolean puedeEditar) {
        return comunidad(puedeEditar, List.of(comentario(3L, "diegomz",
                "<img src=x onerror=alert(1)> ¡Buenísimo!", "PUBLICADO", false, true)));
    }

    public static Comunidad comunidad(boolean puedeEditar, List<Comentario> comentarios) {
        return new Comunidad(1L, puedeEditar,
                List.of(new Media(7L, "FOTO", null, null, "camirojas", LocalDateTime.of(2026, 11, 20, 10, 0))),
                List.of(new Media(8L, "VIDEO", "YOUTUBE", "dQw4w9WgXcQ", "camirojas",
                        LocalDateTime.of(2026, 11, 20, 10, 5))),
                comentarios, new Valoracion(4.5, 2, 4), 3);
    }

    public static Comentario comentario(long id, String autor, String texto, String estado, boolean puedeEliminar,
                                        boolean puedeReportar) {
        return new Comentario(id, autor, "avatar-3", texto, LocalDateTime.of(2026, 11, 20, 11, 0), puedeEliminar,
                estado, puedeReportar);
    }

    /** Comentario tal como lo ve un ADMIN en el panel de moderacion. */
    public static ComentarioModeracion moderacion(long id, String texto, String estado) {
        return new ComentarioModeracion(id, 1L, "Copa Andina de Valorant", "diegomz", "gamer2", texto,
                LocalDateTime.of(2026, 11, 20, 11, 0), estado, "Posible lenguaje ofensivo", 2,
                List.of("OFENSIVO", "SPAM"), null, null, null);
    }

    public static PanelModeracion panel(String estado, List<ComentarioModeracion> comentarios) {
        return new PanelModeracion(estado, Map.of("EN_REVISION", 3L, "PUBLICADO", 17L, "RECHAZADO", 5L),
                comentarios);
    }

    public static Filtros filtros() {
        return new Filtros(List.of("Valorant"), List.of("Torneo"), List.of("Chile"), List.of("Santiago"),
                List.of("PRESENCIAL", "ONLINE"));
    }

    public static Perfil perfil(String cuenta) {
        return new Perfil(cuenta, "Camila Rojas", "camirojas", "avatar-2", List.of("Valorant"),
                true, false, true);
    }

    public static Authentication gamer() {
        return autenticacion(new ApiUser("gamer1", "Camila Rojas", List.of("USER"), TOKEN_GAMER,
                Instant.now().plusSeconds(3600)), "USER");
    }

    public static Authentication admin() {
        return autenticacion(new ApiUser("admin", "Administrador", List.of("ADMIN", "USER"), TOKEN_ADMIN,
                Instant.now().plusSeconds(3600)), "ADMIN", "USER");
    }

    private static Authentication autenticacion(ApiUser user, String... roles) {
        var auths = java.util.Arrays.stream(roles).map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList();
        return UsernamePasswordAuthenticationToken.authenticated(user, null, auths);
    }
}
