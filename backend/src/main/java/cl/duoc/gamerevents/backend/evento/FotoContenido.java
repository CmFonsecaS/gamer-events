package cl.duoc.gamerevents.backend.evento;

import java.util.Arrays;
import java.util.Objects;

/** Imagen subida por un usuario, tal como se guardó en la base de datos. */
public record FotoContenido(byte[] contenido, String tipoContenido) {

    @Override
    public boolean equals(Object o) {
        return o instanceof FotoContenido f && Arrays.equals(contenido, f.contenido)
                && Objects.equals(tipoContenido, f.tipoContenido);
    }

    @Override
    public int hashCode() {
        return 31 * Arrays.hashCode(contenido) + Objects.hashCode(tipoContenido);
    }

    /** No imprime los bytes de la imagen, solo su tamaño. */
    @Override
    public String toString() {
        return "FotoContenido[tipo=" + tipoContenido + ", bytes=" + (contenido == null ? 0 : contenido.length) + "]";
    }
}
