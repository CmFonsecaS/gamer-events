package cl.duoc.gamerevents.backend.comunidad;

/** Datos enviados por el usuario que no cumplen las reglas. El mensaje se muestra tal cual al usuario. */
public class SolicitudInvalidaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
