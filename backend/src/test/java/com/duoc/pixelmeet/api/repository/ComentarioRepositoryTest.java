package com.duoc.pixelmeet.api.repository;

import com.duoc.pixelmeet.api.model.Comentario;
import com.duoc.pixelmeet.api.model.Evento;
import com.duoc.pixelmeet.api.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida las consultas de comentarios: ultimos primero, busqueda dentro del evento y autoria. */
class ComentarioRepositoryTest extends RepositorioTestBase {

    private static final LocalDateTime HOY = LocalDateTime.of(2026, 11, 1, 12, 0);

    @Autowired
    private ComentarioRepository comentarios;

    @Test
    void consultasDeComentariosPorEventoYAutor() {
        // Arrange
        Usuario autor = usuario("autor", "autor_gamer");
        Usuario lector = usuario("lector", "lector_gamer");
        Evento evento = evento("Copa", HOY.plusDays(5), autor);
        Evento otro = evento("Otro", HOY.plusDays(6), autor);
        em.persist(new Comentario(evento, autor, "Primero", HOY.minusHours(2)));
        Comentario ultimo = em.persist(new Comentario(evento, autor, "Ultimo", HOY));
        em.persist(new Comentario(otro, autor, "De otro evento", HOY));
        em.flush();

        // Act
        List<Comentario> delEvento = comentarios.findTop50ByEventoIdOrderByCreadoEnDesc(evento.getId());

        // Assert
        assertThat(delEvento).extracting(Comentario::getTexto).containsExactly("Ultimo", "Primero");
        assertThat(comentarios.findByIdAndEventoId(ultimo.getId(), evento.getId())).containsSame(ultimo);
        assertThat(comentarios.findByIdAndEventoId(ultimo.getId(), otro.getId())).isEmpty();
        assertThat(comentarios.existsByAutorId(autor.getId())).isTrue();
        assertThat(comentarios.existsByAutorId(lector.getId())).isFalse();
    }
}
