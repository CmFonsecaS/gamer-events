package cl.duoc.gamerevents.backend.evento;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.Size;

/** Servicios disponibles para quienes asisten al evento. */
@Embeddable
public record Servicios(
        boolean estacionamiento,
        @Column(name = "locomocion_colectiva") boolean locomocionColectiva,
        @Column(name = "servicio_comida") boolean comida,
        boolean alojamiento,
        @Column(name = "detalle_servicios") @Size(max = 255) String detalle) {
}
