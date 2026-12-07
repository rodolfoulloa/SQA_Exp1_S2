package com.duoc.pixelmeet.api.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida la normalizacion del texto y la deteccion de lenguaje ofensivo, amenazas y contenido ilegal. */
class FiltroContenidoTest {

    private final FiltroContenido filtro = new FiltroContenido();

    // ---------------- Normalizacion ----------------

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "¡Eres un ID1OTA, c.o.c.a.i.n.a!  | eres un idiota cocaina",
            "IMBÉCIL                          | imbecil",
            "M13RD4                           | mierda",
            "p@$4 y 7r3s                      | pasa y tres",
            "c.o.c.a.i.n.a                    | cocaina",
            "p-u_t*a                          | puta",
            "eres i d i o t a ya              | eres idiota ya",
            "  muchos     espacios   ???      | muchos espacios",
            "Ñandú pingüino                   | nandu pinguino"
    })
    void normalizaMayusculasTildesSimbolosYLetrasSeparadas(String texto, String esperado) {
        // Arrange / Act
        String normalizado = FiltroContenido.normalizar(texto);

        // Assert
        assertThat(normalizado).isEqualTo(esperado);
    }

    @Test
    void normalizarUnTextoSinLetrasLoDejaVacio() {
        // Arrange
        String texto = "!!! ??? ...";

        // Act
        String normalizado = FiltroContenido.normalizar(texto);

        // Assert
        assertThat(normalizado).isEmpty();
    }

    // ---------------- Deteccion por categoria ----------------

    @ParameterizedTest
    @ValueSource(strings = {"Eres un idiota", "IMBÉCIL", "qué M13RD4 de torneo", "eres un i d i o t a",
            "p.u.t.a", "hijo de puta", "hijo-de-puta", "Hijo.De.Puta", "ctm", "Basura humana", "subnormal!!"})
    void detectaLenguajeOfensivoAunqueSeDisfrace(String texto) {
        // Arrange / Act
        Optional<String> categoria = filtro.revisar(texto);

        // Assert
        assertThat(categoria).contains("lenguaje ofensivo");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Te voy a MATAR", "sé dónde vives", "Mátate", "ojalá te mueras", "Muérete ya"})
    void detectaAmenazasOAcoso(String texto) {
        // Arrange / Act
        Optional<String> categoria = filtro.revisar(texto);

        // Assert
        assertThat(categoria).contains("amenazas o acoso");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Vendo p@sta b@se", "c.o.c.a.i.n.a barata", "Vendo armas", "cuentas robadas aqui",
            "bajen el KEYGEN", "descarga pirata del juego", "Tarjetas clonadas"})
    void detectaContenidoIlegal(String texto) {
        // Arrange / Act
        Optional<String> categoria = filtro.revisar(texto);

        // Assert
        assertThat(categoria).contains("contenido ilegal");
    }

    @Test
    void siHayVariasCategoriasDevuelveLaPrimeraDeLaLista() {
        // Arrange
        String texto = "idiota, vendo armas";

        // Act
        Optional<String> categoria = filtro.revisar(texto);

        // Assert
        assertThat(categoria).contains("lenguaje ofensivo");
    }

    // ---------------- Textos adecuados ----------------

    @ParameterizedTest
    @ValueSource(strings = {"La disputa fue épica", "Mi computador nuevo corre todo", "Buen torneo, gg wp",
            "Fue estupendo", "Qué imbecilidad de regla", "Vendo entradas", "Nos vemos a las 7"})
    void noMarcaPalabrasInocentesQueContienenUnTermino(String texto) {
        // Arrange / Act
        Optional<String> categoria = filtro.revisar(texto);

        // Assert
        assertThat(categoria).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    void textoNuloOEnBlancoNoSeMarca(String texto) {
        // Arrange / Act
        Optional<String> categoria = filtro.revisar(texto);

        // Assert
        assertThat(categoria).isEmpty();
    }
}
