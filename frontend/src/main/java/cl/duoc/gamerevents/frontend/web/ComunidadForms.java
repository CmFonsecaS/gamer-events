package cl.duoc.gamerevents.frontend.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Formularios de comunidad del detalle del evento. Se validan aquí y nuevamente en el backend. */
public final class ComunidadForms {

    private ComunidadForms() {
    }

    public record ComentarioForm(
            @NotBlank(message = "Escribe un comentario.")
            @Size(max = 500, message = "El comentario admite hasta 500 caracteres.") String texto) {
    }

    public record ValoracionForm(
            @NotNull(message = "Elige de 1 a 5 estrellas.")
            @Min(value = 1, message = "Elige de 1 a 5 estrellas.")
            @Max(value = 5, message = "Elige de 1 a 5 estrellas.") Integer puntaje) {
    }

    public record VideoForm(
            @NotBlank(message = "Pega el enlace del video de YouTube.")
            @Size(max = 200, message = "El enlace admite hasta 200 caracteres.") String url,
            @NotBlank(message = "Escribe un título para el video.")
            @Size(max = 100, message = "El título admite hasta 100 caracteres.") String titulo) {
    }

    public record FotoForm(
            @NotBlank(message = "Escribe una descripción para la foto.")
            @Size(max = 150, message = "La descripción admite hasta 150 caracteres.") String descripcion) {
    }

    public record CompartirForm(
            @Size(max = 280, message = "El mensaje admite hasta 280 caracteres.") String mensaje) {
    }
}
