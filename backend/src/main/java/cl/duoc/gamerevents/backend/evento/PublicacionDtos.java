package cl.duoc.gamerevents.backend.evento;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Solicitudes para publicar y moderar eventos. */
public final class PublicacionDtos {

    private PublicacionDtos() {
    }

    public record NuevoOrganizador(
            @NotBlank @Size(max = 100) String nombre,
            @NotBlank @Email @Size(max = 120) String email,
            @Size(max = 200) String sitioWeb) {
    }

    public record NuevoEvento(
            @NotBlank @Size(max = 120) String nombre,
            @NotBlank @Size(max = 255) String resumen,
            @NotBlank @Size(max = 4000) String descripcion,
            @NotNull @Positive Long videojuego,
            @NotNull @Positive Long categoria,
            @NotNull Modalidad modalidad,
            @NotNull LocalDateTime fechaInicio,
            @NotNull LocalDateTime fechaFin,
            @NotBlank @Size(max = 60) String pais,
            @NotBlank @Size(max = 60) String ciudad,
            @Size(max = 200) String direccion,
            @Size(max = 255) String enlaceAcceso,
            @NotBlank @Size(max = 2000) String requisitos,
            @NotBlank @Size(max = 2000) String infoInscripcion,
            @Min(0) @Max(10_000_000) int precio,
            @Min(1) @Max(100_000) int cupos,
            @NotNull @Valid Servicios servicios,
            @NotNull @Size(max = 10) List<@NotNull @Valid Expositor> expositores,
            @NotNull @Valid NuevoOrganizador organizador) {
    }

    public record Destacado(@NotNull Boolean destacado) {
    }
}
