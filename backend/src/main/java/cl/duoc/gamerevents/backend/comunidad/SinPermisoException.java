package cl.duoc.gamerevents.backend.comunidad;

/** El usuario no puede realizar la acción (responde 403). */
public class SinPermisoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public SinPermisoException() {
        super("No tienes permiso para realizar esta acción.");
    }
}
