package com.duoc.pixelmeet.api.repository;

import com.duoc.pixelmeet.api.model.Banner;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Valida que solo se entreguen los banners activos ordenados por su orden. */
class BannerRepositoryTest extends RepositorioTestBase {

    @Autowired
    private BannerRepository banners;

    @Test
    void findByActivoTrueOrderByOrdenAscOmiteLosInactivos() {
        // Arrange
        em.persist(new Banner("Tercero", "Mensaje", "Ver", "c.svg", 3));
        em.persist(new Banner("Primero", "Mensaje", "Ver", "a.svg", 1));
        Banner inactivo = new Banner("Inactivo", "Mensaje", "Ver", "b.svg", 2);
        inactivo.setActivo(false);
        em.persist(inactivo);

        // Act
        List<Banner> activos = banners.findByActivoTrueOrderByOrdenAsc();

        // Assert
        assertThat(activos).extracting(Banner::getMarca).containsExactly("Primero", "Tercero");
    }
}
