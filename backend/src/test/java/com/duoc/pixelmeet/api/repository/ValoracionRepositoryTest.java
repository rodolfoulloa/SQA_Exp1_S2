package com.duoc.pixelmeet.api.repository;

import com.duoc.pixelmeet.api.model.Evento;
import com.duoc.pixelmeet.api.model.Usuario;
import com.duoc.pixelmeet.api.model.Valoracion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida las consultas de valoraciones: voto del usuario, total, promedio y autoria. */
class ValoracionRepositoryTest extends RepositorioTestBase {

    private static final LocalDateTime HOY = LocalDateTime.of(2026, 11, 1, 12, 0);

    @Autowired
    private ValoracionRepository valoraciones;

    @Test
    void promedioYConteoDeValoraciones() {
        // Arrange
        Usuario ana = usuario("ana", "ana_gamer");
        Usuario beto = usuario("beto", "beto_gamer");
        Usuario ciro = usuario("ciro", "ciro_gamer");
        Evento evento = evento("Copa", HOY.plusDays(5), ana);
        Evento sinVotos = evento("Sin votos", HOY.plusDays(6), ana);
        em.persist(new Valoracion(evento, ana, 5, HOY));
        em.persist(new Valoracion(evento, beto, 2, HOY));
        em.flush();

        // Act
        double promedio = valoraciones.promedio(evento.getId());

        // Assert
        assertThat(promedio).isEqualTo(3.5);
        assertThat(valoraciones.promedio(sinVotos.getId())).isZero();
        assertThat(valoraciones.countByEventoId(evento.getId())).isEqualTo(2);
        assertThat(valoraciones.findByEventoIdAndUsuarioId(evento.getId(), beto.getId()))
                .hasValueSatisfying(v -> assertThat(v.getEstrellas()).isEqualTo(2));
        assertThat(valoraciones.findByEventoIdAndUsuarioId(evento.getId(), ciro.getId())).isEmpty();
        assertThat(valoraciones.existsByUsuarioId(ana.getId())).isTrue();
        assertThat(valoraciones.existsByUsuarioId(ciro.getId())).isFalse();
    }
}
