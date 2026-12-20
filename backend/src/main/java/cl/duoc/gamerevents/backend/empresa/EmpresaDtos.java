package cl.duoc.gamerevents.backend.empresa;

import java.util.List;
import java.util.Set;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Solicitudes y respuestas de las cuentas de empresa y de la publicidad del sitio. */
public final class EmpresaDtos {

    private EmpresaDtos() {
    }

    public record DatosMarca(@NotBlank @Size(max = 80) String nombre, @NotBlank @Size(max = 255) String descripcion,
            @Size(max = 200) String sitioWeb, @NotNull @Size(max = 50) Set<@NotNull Long> eventos) {
    }

    public record DatosPublicidad(@NotNull @Positive Long marcaId, @NotBlank @Size(max = 100) String titulo,
            @NotBlank @Size(max = 200) String texto, boolean activo, @NotEmpty Set<@NotNull Seccion> secciones) {
    }

    public record MarcaDto(Long id, String nombre, String descripcion, String sitioWeb, List<Long> eventos) {
    }

    public record PublicidadDto(Long id, Long marcaId, String marca, String titulo, String texto, String imagen,
            boolean activo, List<Seccion> secciones) {
    }

    /** Evento que la empresa puede elegir para sus marcas. */
    public record EventoElegible(Long id, String nombre) {
    }

    public record PanelEmpresa(String nombre, String sitioWeb, List<MarcaDto> marcas,
            List<PublicidadDto> publicidades, List<EventoElegible> eventos, List<Seccion> secciones) {
    }

    /** Publicidad tal como se muestra a los visitantes. */
    public record Aviso(String titulo, String texto, String imagen, String marca, String enlace) {
    }

    public record MarcaPresente(String nombre, String descripcion, String sitioWeb) {
    }

    public record PresenciaEvento(List<MarcaPresente> marcas, List<Aviso> publicidad) {
    }
}
