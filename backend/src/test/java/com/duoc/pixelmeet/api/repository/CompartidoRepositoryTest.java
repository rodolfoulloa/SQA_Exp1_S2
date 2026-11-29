package com.duoc.pixelmeet.api.repository;

import com.duoc.pixelmeet.api.model.CanalCompartir;
import com.duoc.pixelmeet.api.model.Compartido;
import com.duoc.pixelmeet.api.model.Evento;
import com.duoc.pixelmeet.api.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida el conteo de compartidos y el muro de los 6 ultimos compartidos en el sitio. */
class CompartidoRepositoryTest extends RepositorioTestBase {

    private static final LocalDateTime HOY = LocalDateTime.of(2026, 11, 1, 12, 0);

    @Autowired
    private CompartidoRepository compartidos;

    @Test
    void consultasDeCompartidosPorEventoCanalYUsuario() {
        // Arrange
        Usuario usuario = usuario("fan", "fan_gamer");
        Usuario otro = usuario("nadie", "nadie_gamer");
        Evento evento = evento("Copa", HOY.plusDays(5), usuario);
        for (int i = 0; i < 7; i++) {
            em.persist(new Compartido(evento, usuario, CanalCompartir.SITIO, "Mensaje " + i, HOY.plusMinutes(i)));
        }
        em.persist(new Compartido(evento, usuario, CanalCompartir.X, null, HOY.plusHours(1)));
        em.flush();

        // Act
        List<Compartido> muro = compartidos.findTop6ByCanalOrderByCreadoEnDesc(CanalCompartir.SITIO);

        // Assert
        assertThat(muro).hasSize(6).first().extracting(Compartido::getMensaje).isEqualTo("Mensaje 6");
        assertThat(muro).allMatch(c -> c.getCanal() == CanalCompartir.SITIO);
        assertThat(compartidos.countByEventoId(evento.getId())).isEqualTo(8);
        assertThat(compartidos.existsByUsuarioId(usuario.getId())).isTrue();
        assertThat(compartidos.existsByUsuarioId(otro.getId())).isFalse();
    }
}
