package cl.duoc.gamerevents.backend.comunidad;

/** Se alcanzó el máximo de elementos permitidos (responde 409). */
public class LimiteAlcanzadoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public LimiteAlcanzadoException(String mensaje) {
        super(mensaje);
    }
}
