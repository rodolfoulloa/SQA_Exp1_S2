package com.duoc.pixelmeet.api.repository;

import com.duoc.pixelmeet.api.model.Evento;
import com.duoc.pixelmeet.api.model.Modalidad;
import com.duoc.pixelmeet.api.model.Rol;
import com.duoc.pixelmeet.api.model.Usuario;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDateTime;

/**
 * Base de las pruebas de repositorios: levanta solo la capa JPA sobre una base H2 embebida propia
 * (sin datos iniciales) y revierte cada prueba al terminar. Todas las subclases comparten el mismo contexto.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
abstract class RepositorioTestBase {

    @Autowired
    protected TestEntityManager em;

    protected Rol rol(String nombre) {
        return em.persist(new Rol(nombre));
    }

    protected Usuario usuario(String username, String nombreUsuario, Rol... roles) {
        Usuario u = new Usuario(username, username + "@correo.cl", "hash", "Nombre " + username, nombreUsuario);
        for (Rol r : roles) {
            u.agregarRol(r);
        }
        return em.persist(u);
    }

    protected Evento evento(String nombre, LocalDateTime fecha, Usuario publicadoPor) {
        Evento e = new Evento(nombre, "Valorant", "Torneo", Modalidad.ONLINE, "Chile", "Santiago", fecha,
                "Resumen", "Descripcion", "Liga", "Ninguno", "Formulario", "Gratis").publicadoPor(publicadoPor);
        return em.persist(e);
    }
}
