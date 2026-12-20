package cl.duoc.gamerevents.backend.evento;

import java.time.Duration;
import java.util.Arrays;
import java.util.Objects;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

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

    /** Entrega la imagen con su tipo validado; el navegador no debe intentar adivinar otro tipo. */
    public ResponseEntity<byte[]> comoRespuesta() {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(tipoContenido))
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)).cachePrivate())
                .header("X-Content-Type-Options", "nosniff")
                .body(contenido);
    }

    /** No imprime los bytes de la imagen, solo su tamaño. */
    @Override
    public String toString() {
        return "FotoContenido[tipo=" + tipoContenido + ", bytes=" + (contenido == null ? 0 : contenido.length) + "]";
    }
}
