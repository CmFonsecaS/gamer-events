package cl.duoc.gamerevents.frontend.web;

import java.util.List;

import cl.duoc.gamerevents.frontend.api.ApiModels.DatosMarca;
import cl.duoc.gamerevents.frontend.api.ApiModels.DatosPublicidad;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Formularios del panel de empresa. Se validan aquí y nuevamente en el backend. */
public final class EmpresaForms {

    private EmpresaForms() {
    }

    public record MarcaForm(
            @NotBlank(message = "Escribe el nombre de la marca.")
            @Size(max = 80, message = "El nombre admite hasta 80 caracteres.") String nombre,
            @NotBlank(message = "Escribe una descripción de la marca.")
            @Size(max = 255, message = "La descripción admite hasta 255 caracteres.") String descripcion,
            @Size(max = 200, message = "El sitio web admite hasta 200 caracteres.") String sitioWeb,
            List<Long> eventos) {

        DatosMarca comoSolicitud() {
            return new DatosMarca(nombre, descripcion, sitioWeb, eventos == null ? List.of() : eventos);
        }
    }

    public record PublicidadForm(
            @NotNull(message = "Elige una marca.") Long marcaId,
            @NotBlank(message = "Escribe el título de la publicidad.")
            @Size(max = 100, message = "El título admite hasta 100 caracteres.") String titulo,
            @NotBlank(message = "Escribe el texto de la publicidad.")
            @Size(max = 200, message = "El texto admite hasta 200 caracteres.") String texto,
            Boolean activo,
            @NotEmpty(message = "Elige al menos una sección del sitio.") List<String> secciones) {

        /** El navegador no envía la casilla sin marcar: equivale a false. */
        public PublicidadForm {
            activo = Boolean.TRUE.equals(activo);
        }

        DatosPublicidad comoSolicitud() {
            return new DatosPublicidad(marcaId, titulo, texto, activo, secciones);
        }
    }
}
