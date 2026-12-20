package cl.duoc.gamerevents.backend.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.validation.BindException;

import cl.duoc.gamerevents.backend.comunidad.LimiteAlcanzadoException;
import cl.duoc.gamerevents.backend.comunidad.NoEncontradoException;
import cl.duoc.gamerevents.backend.comunidad.SinPermisoException;
import cl.duoc.gamerevents.backend.comunidad.SolicitudInvalidaException;
import jakarta.validation.ConstraintViolationException;

/**
 * Respuestas de error uniformes y sin detalles internos (sin stack traces, clases ni SQL).
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler({BindException.class, HandlerMethodValidationException.class,
            ConstraintViolationException.class, MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            MissingServletRequestPartException.class, MultipartException.class})
    public ProblemDetail solicitudInvalida(Exception ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Parámetros de la solicitud no válidos.");
    }

    /** Mensajes de validación redactados por la aplicación (no contienen datos internos). */
    @ExceptionHandler(SolicitudInvalidaException.class)
    public ProblemDetail reglaNoCumplida(SolicitudInvalidaException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ProblemDetail archivoMuyGrande(MaxUploadSizeExceededException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONTENT_TOO_LARGE, "La imagen supera el tamaño máximo de 3 MB.");
    }

    /** Dos solicitudes simultáneas con el mismo dato único: la base de datos rechaza la segunda. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail datoRepetido(DataIntegrityViolationException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Ya existe un registro con esos datos.");
    }

    @ExceptionHandler(LimiteAlcanzadoException.class)
    public ProblemDetail limite(LimiteAlcanzadoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(SinPermisoException.class)
    public ProblemDetail sinPermiso(SinPermisoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler(NoEncontradoException.class)
    public ProblemDetail noExiste(NoEncontradoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Recurso no encontrado.");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ProblemDetail noEncontrado(NoResourceFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Recurso no encontrado.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ProblemDetail metodoNoPermitido(HttpRequestMethodNotSupportedException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.METHOD_NOT_ALLOWED, "Método no permitido.");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ProblemDetail tipoNoSoportado(HttpMediaTypeNotSupportedException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de contenido no soportado.");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail errorInterno(Exception ex) {
        log.error("Error no controlado en la API", ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor.");
    }
}
