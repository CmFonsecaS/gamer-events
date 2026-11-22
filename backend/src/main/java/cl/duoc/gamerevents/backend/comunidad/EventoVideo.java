package cl.duoc.gamerevents.backend.comunidad;

import java.time.LocalDateTime;

import cl.duoc.gamerevents.backend.auth.Usuario;
import cl.duoc.gamerevents.backend.evento.Evento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Video de YouTube de un evento: solo se guarda el identificador validado del video. */
@Entity
@Table(name = "evento_video")
public class EventoVideo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id")
    private Evento evento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(name = "youtube_id")
    private String youtubeId;

    private String titulo;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    protected EventoVideo() {
    }

    public EventoVideo(Evento evento, Usuario usuario, String youtubeId, String titulo) {
        this.evento = evento;
        this.usuario = usuario;
        this.youtubeId = youtubeId;
        this.titulo = titulo;
        this.fechaCreacion = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Evento getEvento() { return evento; }
    public Usuario getUsuario() { return usuario; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public String getYoutubeId() { return youtubeId; }
    public String getTitulo() { return titulo; }
}
