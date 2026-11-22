package cl.duoc.gamerevents.frontend.api;

/**
 * El backend rechazó la acción del usuario (datos no válidos, sin permiso o límite alcanzado).
 * El mensaje es apto para mostrarse al usuario.
 */
public class AccionRechazadaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public AccionRechazadaException(String mensaje) {
        super(mensaje);
    }
}
