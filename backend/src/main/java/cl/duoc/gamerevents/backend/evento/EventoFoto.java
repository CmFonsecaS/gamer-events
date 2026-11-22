package cl.duoc.gamerevents.backend.evento;

import java.time.LocalDateTime;

import cl.duoc.gamerevents.backend.auth.Usuario;
import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Foto de un evento. Las fotos del sitio tienen una URL a /img/...; las que suben los usuarios
 * guardan la imagen (ya validada y recodificada) en la columna contenido.
 */
@Entity
@Table(name = "evento_foto")
public class EventoFoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id")
    private Evento evento;

    private String url;

    @Basic(fetch = FetchType.LAZY)
    private byte[] contenido;

    @Column(name = "tipo_contenido")
    private String tipoContenido;

    private String descripcion;

    private int orden;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    protected EventoFoto() {
    }

    /** Foto subida por un usuario. */
    public EventoFoto(Evento evento, Usuario usuario, byte[] contenido, String tipoContenido, String descripcion,
            int orden) {
        this.evento = evento;
        this.usuario = usuario;
        this.contenido = contenido.clone();
        this.tipoContenido = tipoContenido;
        this.descripcion = descripcion;
        this.orden = orden;
        this.fechaCreacion = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getUrl() { return url; }
    public String getTipoContenido() { return tipoContenido; }
    public String getDescripcion() { return descripcion; }
    public int getOrden() { return orden; }
    public Usuario getUsuario() { return usuario; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
}
