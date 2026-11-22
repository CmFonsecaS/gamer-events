package cl.duoc.gamerevents.backend.comunidad;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Solicitudes y respuestas de la API de comunidad (comentarios, valoraciones, videos y compartidos). */
public final class ComunidadDtos {

    private ComunidadDtos() {
    }

    // ---------- Solicitudes ----------

    public record NuevoComentario(@NotBlank @Size(max = 500) String texto) {
    }

    public record NuevaValoracion(@NotNull @Min(1) @Max(5) Integer puntaje) {
    }

    public record NuevoVideo(@NotBlank @Size(max = 200) String url, @NotBlank @Size(max = 100) String titulo) {
    }

    public record NuevoCompartido(@Size(max = 280) String mensaje) {
    }

    // ---------- Respuestas ----------

    public record ComentarioDto(Long id, String autor, String texto, LocalDateTime fecha, boolean puedeEliminar) {
    }

    public record VideoDto(Long id, String youtubeId, String titulo, String autor) {
    }

    public record ValoracionDto(Double promedio, long total, Integer miPuntaje) {
    }

    /** Todo lo que la comunidad aporta a un evento, visto por el usuario autenticado. */
    public record ComunidadEvento(List<ComentarioDto> comentarios, List<VideoDto> videos, ValoracionDto valoracion,
            long vecesCompartido) {
    }

    public record CompartidoDto(Long id, Long eventoId, String evento, String videojuego, String imagenPortada,
            String autor, String mensaje, LocalDateTime fecha) {
    }

    public record Creado(Long id) {
    }
}
