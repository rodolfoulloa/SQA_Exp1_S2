package com.duoc.pixelmeet.api.repository;

import com.duoc.pixelmeet.api.model.MotivoReporte;
import com.duoc.pixelmeet.api.model.ReporteComentario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ReporteComentarioRepository extends JpaRepository<ReporteComentario, Long> {

    boolean existsByComentarioIdAndUsuarioId(Long comentarioId, Long usuarioId);

    long countByComentarioId(Long comentarioId);

    boolean existsByUsuarioId(Long usuarioId);

    /** Motivos de los reportes de un comentario (para el panel de moderacion). */
    @Query("select r.motivo from ReporteComentario r where r.comentario.id = :comentarioId order by r.creadoEn")
    List<MotivoReporte> motivos(Long comentarioId);

    @Modifying
    @Query("delete from ReporteComentario r where r.comentario.id = :comentarioId")
    void eliminarDelComentario(Long comentarioId);
}
