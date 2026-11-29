package com.duoc.pixelmeet.api.repository;

import com.duoc.pixelmeet.api.model.Evento;
import com.duoc.pixelmeet.api.model.MediaEvento;
import com.duoc.pixelmeet.api.model.TipoMedia;
import com.duoc.pixelmeet.api.model.Usuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida las consultas de fotos y videos: orden, conteo por tipo, busqueda dentro del evento y autoria. */
class MediaEventoRepositoryTest extends RepositorioTestBase {

    private static final LocalDateTime HOY = LocalDateTime.of(2026, 11, 1, 12, 0);

    @Autowired
    private MediaEventoRepository media;

    @Test
    void consultasDeMediaPorEventoTipoYUsuario() {
        // Arrange
        Usuario autor = usuario("autor", "autor_gamer");
        Usuario otro = usuario("otro", "otro_gamer");
        Evento evento = evento("Copa", HOY.plusDays(5), autor);
        Evento otroEvento = evento("Otro", HOY.plusDays(6), autor);
        MediaEvento video = em.persist(MediaEvento.video(evento, autor, "YOUTUBE", "dQw4w9WgXcQ", HOY.plusMinutes(5)));
        MediaEvento foto = em.persist(MediaEvento.foto(evento, autor,
                "0f8fad5b-d9cb-469f-a165-70867728950e.png", "image/png", HOY));
        em.flush();

        // Act
        List<MediaEvento> lista = media.findByEventoIdOrderByCreadoEnAsc(evento.getId());

        // Assert
        assertThat(lista).containsExactly(foto, video);
        assertThat(media.countByEventoIdAndTipo(evento.getId(), TipoMedia.FOTO)).isEqualTo(1);
        assertThat(media.countByEventoIdAndTipo(otroEvento.getId(), TipoMedia.VIDEO)).isZero();
        assertThat(media.findByIdAndEventoId(foto.getId(), evento.getId())).containsSame(foto);
        assertThat(media.findByIdAndEventoId(foto.getId(), otroEvento.getId())).isEmpty();
        assertThat(media.existsBySubidoPorId(autor.getId())).isTrue();
        assertThat(media.existsBySubidoPorId(otro.getId())).isFalse();
    }
}
