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

/** Evento compartido por un usuario en el muro de la comunidad. */
@Entity
@Table(name = "compartido")
public class Compartido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id")
    private Evento evento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    private String mensaje;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    protected Compartido() {
    }

    public Compartido(Evento evento, Usuario usuario, String mensaje) {
        this.evento = evento;
        this.usuario = usuario;
        this.mensaje = mensaje;
        this.fechaCreacion = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Evento getEvento() { return evento; }
    public Usuario getUsuario() { return usuario; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public String getMensaje() { return mensaje; }
}
