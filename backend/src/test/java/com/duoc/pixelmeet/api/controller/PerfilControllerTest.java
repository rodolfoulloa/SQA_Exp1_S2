package com.duoc.pixelmeet.api.controller;

import com.duoc.pixelmeet.api.dto.PerfilDto;
import com.duoc.pixelmeet.api.dto.PerfilRequest;
import com.duoc.pixelmeet.api.service.PerfilService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** Valida que el perfil siempre se lea y actualice para el usuario del token. */
@ExtendWith(MockitoExtension.class)
class PerfilControllerTest {

    @Mock
    private PerfilService perfilService;

    @InjectMocks
    private PerfilController controller;

    private final Authentication auth = new TestingAuthenticationToken("gamer1", null);
    private final PerfilDto perfil = new PerfilDto("gamer1", "Camila Rojas", "camirojas", "avatar-2",
            List.of("Valorant"), true, false, true);

    @Test
    void verDevuelveElPerfilDelUsuarioAutenticado() {
        // Arrange
        when(perfilService.obtener("gamer1")).thenReturn(perfil);

        // Act
        PerfilDto res = controller.ver(auth);

        // Assert
        assertThat(res).isSameAs(perfil);
    }

    @Test
    void actualizarDelegaConElUsuarioDelToken() {
        // Arrange
        PerfilRequest req = new PerfilRequest("camirojas", "avatar-2", List.of("Valorant"), true, false, true);
        when(perfilService.actualizar("gamer1", req)).thenReturn(perfil);

        // Act
        PerfilDto res = controller.actualizar(auth, req);

        // Assert
        assertThat(res.nombreUsuario()).isEqualTo("camirojas");
    }
}
