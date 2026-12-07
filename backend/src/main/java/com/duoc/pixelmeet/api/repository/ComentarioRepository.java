package com.duoc.pixelmeet.api.repository;

import com.duoc.pixelmeet.api.model.Comentario;
import com.duoc.pixelmeet.api.model.EstadoComentario;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ComentarioRepository extends JpaRepository<Comentario, Long> {

    List<Comentario> findTop50ByEventoIdOrderByCreadoEnDesc(Long eventoId);

    /**
     * Comentarios que un usuario puede ver en un evento: los publicados y los suyos que estan en revision.
     * Los rechazados y los en revision de otros usuarios quedan ocultos.
     */
    @Query("""
            select c from Comentario c
            where c.evento.id = :eventoId
              and (c.estado = com.duoc.pixelmeet.api.model.EstadoComentario.PUBLICADO
                   or (c.estado = com.duoc.pixelmeet.api.model.EstadoComentario.EN_REVISION
                       and c.autor.id = :usuarioId))
            order by c.creadoEn desc""")
    List<Comentario> visiblesPara(Long eventoId, Long usuarioId, Pageable pagina);

    Optional<Comentario> findByIdAndEventoId(Long id, Long eventoId);

    List<Comentario> findByEstadoOrderByCreadoEnDesc(EstadoComentario estado, Pageable pagina);

    long countByEstado(EstadoComentario estado);

    boolean existsByAutorId(Long usuarioId);
}
