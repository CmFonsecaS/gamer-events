package cl.duoc.gamerevents.backend.perfil;

import java.time.LocalDateTime;
import java.util.List;

import cl.duoc.gamerevents.backend.auth.AuthDtos.LoginResponse;
import cl.duoc.gamerevents.backend.registro.RegistroDtos;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class PerfilDtos {

    private PerfilDtos() {
    }

    public record CambiosPerfil(
            @NotBlank @Pattern(regexp = RegistroDtos.PATRON_USERNAME) String username,
            @NotBlank @Size(max = 100) String nombre,
            @NotBlank @Size(max = 30) String avatar,
            @NotNull @Size(max = 10) List<@NotNull Long> juegos,
            boolean avisarEventos, boolean avisarComentarios, boolean avisarPromociones) {
    }

    public record PerfilDto(String username, String nombre, String email, String rol, String avatar,
            List<Long> juegos, boolean avisarEventos, boolean avisarComentarios, boolean avisarPromociones,
            List<String> avatares, List<Aviso> avisos) {
    }

    /** Novedad que se muestra en el perfil según las opciones elegidas (eventoId y fecha pueden ser null). */
    public record Aviso(String tipo, String titulo, String detalle, Long eventoId, LocalDateTime fecha) {
    }

    /** sesion solo viene si cambió el nombre o el usuario: los tokens anteriores dejan de servir. */
    public record PerfilActualizado(LoginResponse sesion) {
    }
}
