package com.duoc.pixelmeet.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

/** Reporte de un usuario sobre un comentario. Cada usuario puede reportar un comentario una sola vez. */
@Entity
@Table(name = "reportes_comentario",
        uniqueConstraints = @UniqueConstraint(name = "uk_reporte_comentario_usuario",
                columnNames = {"comentario_id", "usuario_id"}))
public class ReporteComentario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "comentario_id")
    private Comentario comentario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MotivoReporte motivo;

    @Column(nullable = false)
    private LocalDateTime creadoEn;

    protected ReporteComentario() {
    }

    public ReporteComentario(Comentario comentario, Usuario usuario, MotivoReporte motivo, LocalDateTime creadoEn) {
        this.comentario = comentario;
        this.usuario = usuario;
        this.motivo = motivo;
        this.creadoEn = creadoEn;
    }

    public Long getId() { return id; }
    public Comentario getComentario() { return comentario; }
    public Usuario getUsuario() { return usuario; }
    public MotivoReporte getMotivo() { return motivo; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
}
