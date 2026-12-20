package cl.duoc.gamerevents.frontend.web;

import java.io.IOException;
import java.time.Duration;
import java.util.Set;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import cl.duoc.gamerevents.frontend.api.AccionRechazadaException;
import cl.duoc.gamerevents.frontend.api.ApiModels.Imagen;

/** Revisión de las imágenes que suben los usuarios y entrega de las que guarda el backend. */
final class Imagenes {

    static final long MAX_BYTES = 3L * 1024 * 1024;
    private static final Set<String> TIPOS = Set.of(MediaType.IMAGE_JPEG_VALUE, MediaType.IMAGE_PNG_VALUE);

    private Imagenes() {
    }

    /** Revisión previa del archivo (el backend valida además el contenido real de la imagen). */
    static String problemaCon(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            return "Selecciona una imagen JPG o PNG.";
        }
        if (archivo.getSize() > MAX_BYTES) {
            return "La imagen supera el tamaño máximo de 3 MB.";
        }
        if (archivo.getContentType() == null || !TIPOS.contains(archivo.getContentType())) {
            return "Solo se aceptan imágenes JPG o PNG.";
        }
        return null;
    }

    static byte[] leer(MultipartFile archivo) {
        try {
            return archivo.getBytes();
        } catch (IOException e) {
            throw new AccionRechazadaException("No se pudo leer la imagen. Inténtalo nuevamente.");
        }
    }

    /** Solo se entregan imágenes JPEG o PNG. */
    static boolean valida(Imagen img) {
        return img.contenido() != null && img.tipo() != null && TIPOS.contains(img.tipo());
    }

    static ResponseEntity<byte[]> responder(Imagen img) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(img.tipo()))
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)).cachePrivate())
                .header("Content-Disposition", "inline")
                .body(img.contenido());
    }
}
