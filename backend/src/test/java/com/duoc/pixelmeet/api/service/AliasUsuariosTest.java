package com.duoc.pixelmeet.api.service;

import com.duoc.pixelmeet.api.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/** Valida la generacion de alias unicos a partir del correo. */
@ExtendWith(MockitoExtension.class)
class AliasUsuariosTest {

    @Mock
    private UsuarioRepository usuarios;

    @InjectMocks
    private AliasUsuarios alias;

    @Test
    void usaLaParteLocalDelCorreoReemplazandoSimbolos() {
        // Arrange
        when(usuarios.existsByNombreUsuarioIgnoreCase(anyString())).thenReturn(false);

        // Act
        String resultado = alias.disponible("ana.perez@correo.cl");

        // Assert
        assertThat(resultado).isEqualTo("ana_perez");
    }

    @Test
    void siElAliasExisteAgregaUnNumeroCorrelativo() {
        // Arrange
        when(usuarios.existsByNombreUsuarioIgnoreCase("ana_perez")).thenReturn(true);
        when(usuarios.existsByNombreUsuarioIgnoreCase("ana_perez_1")).thenReturn(true);
        when(usuarios.existsByNombreUsuarioIgnoreCase("ana_perez_2")).thenReturn(false);

        // Act
        String resultado = alias.disponible("ana.perez@correo.cl");

        // Assert
        assertThat(resultado).isEqualTo("ana_perez_2");
    }

    @Test
    void unaParteLocalCortaSeCompletaHasta3Caracteres() {
        // Arrange
        when(usuarios.existsByNombreUsuarioIgnoreCase(anyString())).thenReturn(false);

        // Act
        String resultado = alias.disponible("ab@correo.cl");

        // Assert
        assertThat(resultado).isEqualTo("ab_");
    }

    @Test
    void unaParteLocalLargaSeRecortaA16Caracteres() {
        // Arrange
        when(usuarios.existsByNombreUsuarioIgnoreCase(anyString())).thenReturn(false);

        // Act
        String resultado = alias.disponible("abcdefghijklmnopqrstuvwxyz@correo.cl");

        // Assert
        assertThat(resultado).isEqualTo("abcdefghijklmnop").hasSize(16);
    }

    @Test
    void sinArrobaOConArrobaAlInicioUsaTodoElTexto() {
        // Arrange
        when(usuarios.existsByNombreUsuarioIgnoreCase(anyString())).thenReturn(false);

        // Act
        String sinArroba = alias.disponible("gamer");
        String arrobaInicial = alias.disponible("@x.cl");

        // Assert
        assertThat(sinArroba).isEqualTo("gamer");
        assertThat(arrobaInicial).isEqualTo("_x_cl");
    }
}
