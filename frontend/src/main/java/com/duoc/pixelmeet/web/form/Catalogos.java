package com.duoc.pixelmeet.web.form;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Opciones que muestran los formularios (la API vuelve a validarlas con su lista blanca). */
public final class Catalogos {

    public static final List<String> JUEGOS = List.of(
            "League of Legends", "Valorant", "Counter-Strike 2", "Fortnite", "Minecraft",
            "Rocket League", "Street Fighter 6", "Tekken 8", "EA Sports FC", "Genshin Impact",
            "Pokémon", "Super Smash Bros.");

    public static final List<String> AVATARES = List.of("avatar-1", "avatar-2", "avatar-3", "avatar-4");

    /** Motivos para reportar un comentario (codigo de la API -> texto visible). */
    public static final Map<String, String> MOTIVOS_REPORTE = motivosReporte();

    private Catalogos() {
    }

    /** Mapa de solo lectura que conserva el orden en que se muestran las opciones. */
    private static Map<String, String> motivosReporte() {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("OFENSIVO", "Lenguaje ofensivo o insultos");
        m.put("ODIO_O_ACOSO", "Odio, amenazas o acoso");
        m.put("ILEGAL", "Contenido ilegal");
        m.put("SPAM", "Spam o publicidad");
        return Collections.unmodifiableMap(m);
    }
}
