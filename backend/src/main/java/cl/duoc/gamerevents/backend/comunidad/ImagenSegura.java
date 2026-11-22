package cl.duoc.gamerevents.backend.comunidad;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Objects;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.stereotype.Component;

/**
 * Valida las imágenes que suben los usuarios y las vuelve a codificar:
 * - Solo JPEG o PNG, reconocidos por su firma binaria (no por la extensión ni el Content-Type declarado).
 * - Tamaño y dimensiones máximas (evita imágenes gigantes que agoten la memoria al descomprimirse).
 * - La imagen se decodifica y se escribe de nuevo: se descartan metadatos (EXIF con ubicación GPS, por
 *   ejemplo) y cualquier contenido extra escondido en el archivo (HTML, scripts, archivos políglotas).
 */
@Component
public class ImagenSegura {

    public static final int MAX_BYTES = 3 * 1024 * 1024;
    private static final int MAX_LADO = 4096;

    public record Imagen(byte[] contenido, String tipo) {

        @Override
        public boolean equals(Object o) {
            return o instanceof Imagen i && Arrays.equals(contenido, i.contenido) && Objects.equals(tipo, i.tipo);
        }

        @Override
        public int hashCode() {
            return 31 * Arrays.hashCode(contenido) + Objects.hashCode(tipo);
        }

        /** No imprime los bytes de la imagen, solo su tamaño. */
        @Override
        public String toString() {
            return "Imagen[tipo=" + tipo + ", bytes=" + (contenido == null ? 0 : contenido.length) + "]";
        }
    }

    public Imagen validarYLimpiar(byte[] datos) {
        if (datos == null || datos.length == 0) {
            throw new SolicitudInvalidaException("Debes seleccionar una imagen.");
        }
        if (datos.length > MAX_BYTES) {
            throw new SolicitudInvalidaException("La imagen supera el tamaño máximo de 3 MB.");
        }
        String formato = formatoPorFirma(datos);
        if (formato == null) {
            throw new SolicitudInvalidaException("Solo se aceptan imágenes JPG o PNG.");
        }
        BufferedImage imagen = leer(datos, formato);
        BufferedImage limpia = "jpeg".equals(formato) ? sinTransparencia(imagen) : imagen;
        try {
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            if (!ImageIO.write(limpia, formato, salida)) {
                throw new SolicitudInvalidaException("No se pudo procesar la imagen.");
            }
            return new Imagen(salida.toByteArray(), "jpeg".equals(formato) ? "image/jpeg" : "image/png");
        } catch (IOException e) {
            throw new SolicitudInvalidaException("No se pudo procesar la imagen.");
        }
    }

    static String formatoPorFirma(byte[] d) {
        if (d.length > 3 && (d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8 && (d[2] & 0xFF) == 0xFF) {
            return "jpeg";
        }
        if (d.length > 8 && (d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G'
                && d[4] == 0x0D && d[5] == 0x0A && d[6] == 0x1A && d[7] == 0x0A) {
            return "png";
        }
        return null;
    }

    /** Lee primero las dimensiones y solo decodifica la imagen si están dentro del límite. */
    private static BufferedImage leer(byte[] datos, String formato) {
        try (ImageInputStream entrada = ImageIO.createImageInputStream(new ByteArrayInputStream(datos))) {
            Iterator<ImageReader> lectores = ImageIO.getImageReadersByFormatName(formato);
            if (entrada == null || !lectores.hasNext()) {
                throw new SolicitudInvalidaException("No se pudo procesar la imagen.");
            }
            ImageReader lector = lectores.next();
            try {
                lector.setInput(entrada, true, true);
                int ancho = lector.getWidth(0);
                int alto = lector.getHeight(0);
                if (ancho <= 0 || alto <= 0 || ancho > MAX_LADO || alto > MAX_LADO) {
                    throw new SolicitudInvalidaException("La imagen debe medir como máximo 4096 x 4096 píxeles.");
                }
                return lector.read(0);
            } finally {
                lector.dispose();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof SolicitudInvalidaException s) {
                throw s;
            }
            throw new SolicitudInvalidaException("El archivo no es una imagen válida.");
        }
    }

    private static BufferedImage sinTransparencia(BufferedImage origen) {
        if (origen.getType() == BufferedImage.TYPE_INT_RGB) {
            return origen;
        }
        BufferedImage rgb = new BufferedImage(origen.getWidth(), origen.getHeight(), BufferedImage.TYPE_INT_RGB);
        var g = rgb.createGraphics();
        try {
            g.drawImage(origen, 0, 0, java.awt.Color.WHITE, null);
        } finally {
            g.dispose();
        }
        return rgb;
    }
}
