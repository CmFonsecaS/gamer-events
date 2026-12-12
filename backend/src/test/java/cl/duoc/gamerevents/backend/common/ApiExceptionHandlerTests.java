package cl.duoc.gamerevents.backend.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import cl.duoc.gamerevents.backend.comunidad.LimiteAlcanzadoException;
import cl.duoc.gamerevents.backend.comunidad.NoEncontradoException;
import cl.duoc.gamerevents.backend.comunidad.SinPermisoException;
import cl.duoc.gamerevents.backend.comunidad.SolicitudInvalidaException;

class ApiExceptionHandlerTests {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    private static void comprobar(int estado, String detalle, ProblemDetail p) {
        assertEquals(estado, p.getStatus());
        assertEquals(detalle, p.getDetail());
    }

    @Test
    void erroresDeLaSolicitud() {
        comprobar(400, "Parámetros de la solicitud no válidos.",
                handler.solicitudInvalida(new IllegalArgumentException("columna interna")));
        comprobar(400, "Falta el texto.", handler.reglaNoCumplida(new SolicitudInvalidaException("Falta el texto.")));
        comprobar(413, "La imagen supera el tamaño máximo de 3 MB.",
                handler.archivoMuyGrande(new MaxUploadSizeExceededException(1)));
        comprobar(405, "Método no permitido.",
                handler.metodoNoPermitido(new HttpRequestMethodNotSupportedException("PATCH")));
        comprobar(415, "Tipo de contenido no soportado.",
                handler.tipoNoSoportado(new HttpMediaTypeNotSupportedException("text/xml")));
    }

    @Test
    void erroresDeLaComunidad() {
        comprobar(409, "Máximo de fotos.", handler.limite(new LimiteAlcanzadoException("Máximo de fotos.")));
        comprobar(403, "No tienes permiso para realizar esta acción.", handler.sinPermiso(new SinPermisoException()));
        comprobar(404, "Recurso no encontrado.", handler.noExiste(new NoEncontradoException()));
        comprobar(404, "Recurso no encontrado.", handler.noEncontrado(mock(NoResourceFoundException.class)));
    }

    @Test
    void unErrorInesperadoNoRevelaDetallesInternos() {
        comprobar(500, "Error interno del servidor.",
                handler.errorInterno(new IllegalStateException("jdbc:mysql://clave-secreta")));
    }
}
