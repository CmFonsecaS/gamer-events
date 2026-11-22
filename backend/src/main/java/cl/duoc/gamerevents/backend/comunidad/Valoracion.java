package cl.duoc.gamerevents.backend.comunidad;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Valoración de 1 a 5 estrellas: una por usuario y evento. */
@Entity
@Table(name = "valoracion")
public class Valoracion {

    @Embeddable
    public static class Clave implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        @Column(name = "evento_id")
        private Long eventoId;

        @Column(name = "usuario_id")
        private Long usuarioId;

        protected Clave() {
        }

        public Clave(Long eventoId, Long usuarioId) {
            this.eventoId = eventoId;
            this.usuarioId = usuarioId;
        }

        public Long getEventoId() { return eventoId; }
        public Long getUsuarioId() { return usuarioId; }

        @Override
        public boolean equals(Object o) {
            return o instanceof Clave c && Objects.equals(eventoId, c.eventoId) && Objects.equals(usuarioId, c.usuarioId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(eventoId, usuarioId);
        }
    }

    @EmbeddedId
    private Clave clave;

    private int puntaje;

    @Column(name = "fecha_creacion")
    private LocalDateTime fechaCreacion;

    protected Valoracion() {
    }

    public Valoracion(Clave clave, int puntaje) {
        this.clave = clave;
        this.puntaje = puntaje;
        this.fechaCreacion = LocalDateTime.now();
    }

    public void cambiarPuntaje(int nuevo) {
        this.puntaje = nuevo;
        this.fechaCreacion = LocalDateTime.now();
    }

    public Clave getClave() { return clave; }
    public int getPuntaje() { return puntaje; }
}
