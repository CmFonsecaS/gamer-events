package cl.duoc.gamerevents.backend.comunidad;

/** El evento o elemento solicitado no existe (responde 404). */
public class NoEncontradoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NoEncontradoException() {
        super("Recurso no encontrado.");
    }
}
