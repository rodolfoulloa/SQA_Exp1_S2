package com.duoc.pixelmeet.api.service;

import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Filtro automatico de comentarios ofensivos o ilegales.
 * <p>
 * Antes de comparar, normaliza el texto para que no se pueda esquivar con mayusculas, tildes, simbolos o numeros
 * en vez de letras ("T0NT0", "id1ota", "c.o.c.a.i.n.a" se detectan igual). La comparacion es por palabra o frase
 * completa, para no marcar palabras inocentes que contienen un termino (por ejemplo "computador" no contiene "puta"
 * como palabra).
 * <p>
 * El filtro no borra nada: si detecta un termino, el comentario queda en revision para que un administrador decida.
 */
@Component
public class FiltroContenido {

    /** Categoria del hallazgo -> terminos (ya normalizados: minusculas, sin tildes). */
    private static final Map<String, List<String>> TERMINOS = new LinkedHashMap<>();

    static {
        TERMINOS.put("lenguaje ofensivo", List.of(
                "idiota", "imbecil", "estupido", "estupida", "tarado", "tarada", "retrasado", "retrasada",
                "mierda", "puta", "puto", "hijo de puta", "conchetumare", "conchatumadre", "ctm", "culiao",
                "culiado", "aweonao", "maricon", "basura humana", "pendejo", "subnormal"));
        TERMINOS.put("amenazas o acoso", List.of(
                "te voy a matar", "te mato", "matate", "suicidate", "te voy a buscar", "se donde vives",
                "ojala te mueras", "muerete"));
        TERMINOS.put("contenido ilegal", List.of(
                "cocaina", "pasta base", "vendo droga", "vendo drogas", "vendo marihuana", "vendo armas",
                "vendo pistola", "cuentas robadas", "tarjetas clonadas", "hackear cuentas", "keygen",
                "juegos pirata", "juegos piratas", "descarga pirata"));
    }

    private static final Pattern NO_LETRAS = Pattern.compile("[^a-z ]+");
    private static final Pattern ESPACIOS = Pattern.compile(" +");
    private static final Pattern LETRAS_SEPARADAS = Pattern.compile("\\b([a-z]) (?=[a-z]\\b)");

    /** Devuelve la categoria detectada, o vacio si el texto parece adecuado. */
    public Optional<String> revisar(String texto) {
        if (texto == null || texto.isBlank()) {
            return Optional.empty();
        }
        String normalizado = " " + normalizar(texto) + " ";
        for (Map.Entry<String, List<String>> categoria : TERMINOS.entrySet()) {
            for (String termino : categoria.getValue()) {
                if (normalizado.contains(" " + termino + " ")) {
                    return Optional.of(categoria.getKey());
                }
            }
        }
        return Optional.empty();
    }

    /** "¡Eres un ID1OTA, c.o.c.a.i.n.a!" -> "eres un idiota cocaina". */
    static String normalizar(String texto) {
        String t = Normalizer.normalize(texto.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        t = t.replace('0', 'o').replace('1', 'i').replace('3', 'e').replace('4', 'a')
                .replace('5', 's').replace('7', 't').replace('@', 'a').replace('$', 's');
        // Los puntos, guiones o asteriscos entre letras sueltas no separan palabras ("c.o.c.a" -> "coca");
        // entre palabras completas si separan ("hijo-de-puta" -> "hijo de puta").
        t = t.replaceAll("(?<=(?<![a-z])[a-z])[.\\-_*]+(?=[a-z](?![a-z]))", "");
        t = ESPACIOS.matcher(NO_LETRAS.matcher(t).replaceAll(" ")).replaceAll(" ").strip();
        // Letras sueltas separadas por espacios se unen ("t o n t o" -> "tonto").
        String anterior;
        do {
            anterior = t;
            t = LETRAS_SEPARADAS.matcher(t).replaceAll("$1");
        } while (!t.equals(anterior));
        return t;
    }
}
