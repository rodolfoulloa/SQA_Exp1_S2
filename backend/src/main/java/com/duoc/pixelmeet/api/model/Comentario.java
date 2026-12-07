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
import org.hibernate.annotations.ColumnDefault;

import java.time.LocalDateTime;

/**
 * Comentario de un usuario sobre un evento. El texto se guarda tal cual y se escapa al mostrarlo.
 * Desde la semana 7 tiene un estado de moderacion (ver {@link EstadoComentario}).
 */
@Entity
@Table(name = "comentarios")
public class Comentario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id")
    private Evento evento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "autor_id")
    private Usuario autor;

    @Column(nullable = false, length = 500)
    private String texto;

    @Column(nullable = false)
    private LocalDateTime creadoEn;

    /** Los comentarios que ya existian en la BD quedan publicados (valor por defecto de la columna). */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @ColumnDefault("'PUBLICADO'")
    private EstadoComentario estado = EstadoComentario.PUBLICADO;

    /** Por que paso a revision: filtro automatico o reportes de usuarios. */
    @Column(length = 200)
    private String motivoRevision;

    /** Administrador que aprobo o rechazo el comentario, cuando y por que. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "moderado_por_id")
    private Usuario moderadoPor;

    private LocalDateTime moderadoEn;

    @Column(length = 200)
    private String motivoModeracion;

    protected Comentario() {
    }

    public Comentario(Evento evento, Usuario autor, String texto, LocalDateTime creadoEn) {
        this.evento = evento;
        this.autor = autor;
        this.texto = texto;
        this.creadoEn = creadoEn;
    }

    public Long getId() { return id; }
    public Evento getEvento() { return evento; }
    public Usuario getAutor() { return autor; }
    public String getTexto() { return texto; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
    public EstadoComentario getEstado() { return estado; }
    public String getMotivoRevision() { return motivoRevision; }
    public Usuario getModeradoPor() { return moderadoPor; }
    public LocalDateTime getModeradoEn() { return moderadoEn; }
    public String getMotivoModeracion() { return motivoModeracion; }

    public boolean estaPublicado() {
        return estado == EstadoComentario.PUBLICADO;
    }

    /** Oculta el comentario hasta que un administrador lo revise. */
    public void enviarARevision(String motivo) {
        this.estado = EstadoComentario.EN_REVISION;
        this.motivoRevision = motivo;
    }

    /** Decision de un administrador: publicar o rechazar. */
    public void moderar(EstadoComentario decision, Usuario administrador, String motivo, LocalDateTime cuando) {
        this.estado = decision;
        this.moderadoPor = administrador;
        this.moderadoEn = cuando;
        this.motivoModeracion = motivo;
    }
}
