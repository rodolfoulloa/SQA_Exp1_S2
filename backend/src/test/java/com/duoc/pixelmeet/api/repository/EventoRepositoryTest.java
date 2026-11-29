package com.duoc.pixelmeet.api.repository;

import com.duoc.pixelmeet.api.model.Evento;
import com.duoc.pixelmeet.api.model.Modalidad;
import com.duoc.pixelmeet.api.model.Rol;
import com.duoc.pixelmeet.api.model.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida las consultas de eventos: futuros recientes y populares, sin dueno, valores distintos y autoria. */
class EventoRepositoryTest extends RepositorioTestBase {

    private static final LocalDateTime HOY = LocalDateTime.of(2026, 11, 1, 12, 0);

    @Autowired
    private EventoRepository eventos;

    private Usuario autor;

    @BeforeEach
    void datos() {
        autor = usuario("autor", "autor_gamer", rol(Rol.USER));
        evento("Pasado", HOY.minusDays(1), autor).interesados(999).publicadoEn(HOY.minusDays(1));
        evento("Viejo popular", HOY.plusDays(5), autor).interesados(500).publicadoEn(HOY.minusDays(10));
        evento("Nuevo", HOY.plusDays(3), autor).interesados(10).publicadoEn(HOY.minusDays(1));
        Evento sinDueno = new Evento("Sin dueno", "Tekken 8", "Meetup", Modalidad.PRESENCIAL, "Peru", "Lima",
                HOY.plusDays(7), "Resumen", "Descripcion", "Club", "Ninguno", "Lugar", "Gratis")
                .publicadoEn(HOY.minusDays(5)).interesados(100);
        em.persist(sinDueno);
        em.flush();
    }

    @Test
    void recientesYPopularesSoloIncluyenEventosFuturos() {
        // Arrange
        PageRequest top = PageRequest.of(0, 2);

        // Act
        List<Evento> recientes = eventos.findByFechaHoraAfterOrderByPublicadoEnDesc(HOY, top);
        List<Evento> populares = eventos.findByFechaHoraAfterOrderByInteresadosDesc(HOY, top);

        // Assert
        assertThat(recientes).extracting(Evento::getNombre).containsExactly("Nuevo", "Sin dueno");
        assertThat(populares).extracting(Evento::getNombre).containsExactly("Viejo popular", "Sin dueno");
    }

    @Test
    void findByPublicadoPorIsNullYExistsByPublicadoPorId() {
        // Arrange
        Usuario sinEventos = usuario("vacio", "vacio_gamer");

        // Act
        List<Evento> sinDueno = eventos.findByPublicadoPorIsNull();

        // Assert
        assertThat(sinDueno).extracting(Evento::getNombre).containsExactly("Sin dueno");
        assertThat(eventos.existsByPublicadoPorId(autor.getId())).isTrue();
        assertThat(eventos.existsByPublicadoPorId(sinEventos.getId())).isFalse();
    }

    @Test
    void losValoresDeFiltroSonDistintosYOrdenados() {
        // Arrange (cuatro eventos con valores repetidos)

        // Act
        List<String> videojuegos = eventos.videojuegos();
        List<String> tipos = eventos.tipos();
        List<String> paises = eventos.paises();
        List<String> ciudades = eventos.ciudades();

        // Assert
        assertThat(videojuegos).containsExactly("Tekken 8", "Valorant");
        assertThat(tipos).containsExactly("Meetup", "Torneo");
        assertThat(paises).containsExactly("Chile", "Peru");
        assertThat(ciudades).containsExactly("Lima", "Santiago");
    }
}
