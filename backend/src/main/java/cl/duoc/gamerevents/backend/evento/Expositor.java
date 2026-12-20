package cl.duoc.gamerevents.backend.evento;

import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Expositor o invitado principal de un evento. */
@Embeddable
public record Expositor(@NotBlank @Size(max = 100) String nombre, @NotBlank @Size(max = 150) String tema) {
}
