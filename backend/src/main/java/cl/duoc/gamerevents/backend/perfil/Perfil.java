package cl.duoc.gamerevents.backend.perfil;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

import cl.duoc.gamerevents.backend.evento.Videojuego;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;

/** Preferencias de una cuenta: avatar, videojuegos de interés y avisos que quiere recibir. */
@Entity
public class Perfil {

    @Id
    @Column(name = "usuario_id")
    private Long usuarioId;

    private String avatar;

    @Column(name = "avisar_eventos")
    private boolean avisarEventos;

    @Column(name = "avisar_comentarios")
    private boolean avisarComentarios;

    @Column(name = "avisar_promociones")
    private boolean avisarPromociones;

    @ManyToMany
    @JoinTable(name = "perfil_videojuego", joinColumns = @JoinColumn(name = "usuario_id"),
            inverseJoinColumns = @JoinColumn(name = "videojuego_id"))
    private Set<Videojuego> juegos = new LinkedHashSet<>();

    protected Perfil() {
    }

    /** Perfil inicial de una cuenta nueva. */
    public Perfil(Long usuarioId) {
        this.usuarioId = usuarioId;
        this.avatar = Avatar.MANDO.codigo();
        this.avisarEventos = true;
        this.avisarComentarios = true;
    }

    public void cambiarAvatar(Avatar nuevo) {
        this.avatar = nuevo.codigo();
    }

    public void cambiarAvisos(boolean eventos, boolean comentarios, boolean promociones) {
        this.avisarEventos = eventos;
        this.avisarComentarios = comentarios;
        this.avisarPromociones = promociones;
    }

    public void cambiarJuegos(Collection<Videojuego> nuevos) {
        juegos.clear();
        juegos.addAll(nuevos);
    }

    public Long getUsuarioId() { return usuarioId; }
    public String getAvatar() { return avatar; }
    public boolean isAvisarEventos() { return avisarEventos; }
    public boolean isAvisarComentarios() { return avisarComentarios; }
    public boolean isAvisarPromociones() { return avisarPromociones; }
    public Set<Videojuego> getJuegos() { return juegos; }
}
