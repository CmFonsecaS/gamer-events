package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import cl.duoc.gamerevents.backend.comunidad.ImagenSegura.Imagen;

class ImagenSeguraTests {

    private static final byte[] FIRMA_PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0};
    private static final byte[] FIRMA_JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};

    private final ImagenSegura segura = new ImagenSegura();

    private static byte[] crear(String formato, int ancho, int alto, int tipo) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(ancho, alto, tipo), formato, out);
        return out.toByteArray();
    }

    private static byte[] unir(byte[]... partes) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] p : partes) {
            out.writeBytes(p);
        }
        return out.toByteArray();
    }

    private static String texto(byte[] datos) {
        return new String(datos, StandardCharsets.ISO_8859_1);
    }

    private String rechazo(byte[] datos) {
        return assertThrows(SolicitudInvalidaException.class, () -> segura.validarYLimpiar(datos)).getMessage();
    }

    @Test
    void aceptaPngYConservaSusDimensiones() throws IOException {
        Imagen r = segura.validarYLimpiar(crear("png", 40, 30, BufferedImage.TYPE_INT_ARGB));
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(r.contenido()));
        assertEquals("image/png", r.tipo());
        assertEquals(40, img.getWidth());
        assertEquals(30, img.getHeight());
    }

    @ParameterizedTest
    @ValueSource(ints = {BufferedImage.TYPE_INT_RGB, BufferedImage.TYPE_BYTE_GRAY})
    void aceptaJpgEnColorYEnGrises(int tipo) throws IOException {
        Imagen r = segura.validarYLimpiar(crear("jpeg", 20, 20, tipo));
        assertEquals("image/jpeg", r.tipo());
        assertEquals("jpeg", ImagenSegura.formatoPorFirma(r.contenido()));
    }

    /** Las fotos de celular pueden incluir la ubicación GPS: no debe llegar a publicarse. */
    @Test
    void eliminaLosMetadatosConLaUbicacionDeLaPersona() throws IOException {
        byte[] jpg = crear("jpeg", 20, 20, BufferedImage.TYPE_INT_RGB);
        byte[] datos = "Exif\0\0GPS=-33.45,-70.66".getBytes(StandardCharsets.ISO_8859_1);
        byte[] segmento = unir(new byte[] {(byte) 0xFF, (byte) 0xE1, 0, (byte) (datos.length + 2)}, datos);
        byte[] conGps = unir(Arrays.copyOf(jpg, 2), segmento, Arrays.copyOfRange(jpg, 2, jpg.length));
        assertTrue(texto(conGps).contains("GPS=-33.45"));
        assertFalse(texto(segura.validarYLimpiar(conGps).contenido()).contains("GPS=-33.45"));
    }

    @Test
    void descartaCodigoEscondidoDespuesDeLaImagen() throws IOException {
        byte[] oculto = unir(crear("png", 20, 20, BufferedImage.TYPE_INT_RGB), "<script>alert(1)</script>".getBytes());
        assertFalse(texto(segura.validarYLimpiar(oculto).contenido()).contains("<script>"));
    }

    @Test
    void rechazaArchivosVaciosGrandesODeOtroTipo() {
        assertEquals("Debes seleccionar una imagen.", rechazo(null));
        assertEquals("Debes seleccionar una imagen.", rechazo(new byte[0]));
        assertEquals("La imagen supera el tamaño máximo de 3 MB.", rechazo(new byte[ImagenSegura.MAX_BYTES + 1]));
        assertEquals("Solo se aceptan imágenes JPG o PNG.", rechazo("<html>hola</html>".getBytes()));
    }

    @Test
    void rechazaImagenesDanadasODemasiadoAnchasOAltas() throws IOException {
        assertEquals("El archivo no es una imagen válida.", rechazo(unir(FIRMA_PNG, "basura".getBytes())));
        assertEquals("El archivo no es una imagen válida.", rechazo(unir(FIRMA_JPG, "basura".getBytes())));
        String limite = "La imagen debe medir como máximo 4096 x 4096 píxeles.";
        assertEquals(limite, rechazo(crear("png", 4097, 1, BufferedImage.TYPE_BYTE_BINARY)));
        assertEquals(limite, rechazo(crear("png", 1, 4097, BufferedImage.TYPE_BYTE_BINARY)));
    }

    /** Basta con que un solo byte de la firma sea distinto para no reconocer el formato. */
    @Test
    void laFirmaDebeCoincidirCompleta() {
        assertEquals("png", ImagenSegura.formatoPorFirma(FIRMA_PNG));
        assertEquals("jpeg", ImagenSegura.formatoPorFirma(FIRMA_JPG));
        for (int i = 0; i < 8; i++) {
            byte[] alterada = FIRMA_PNG.clone();
            alterada[i] = 0x55;
            assertNull(ImagenSegura.formatoPorFirma(alterada));
        }
        for (int i = 0; i < 3; i++) {
            byte[] alterada = FIRMA_JPG.clone();
            alterada[i] = 0x55;
            assertNull(ImagenSegura.formatoPorFirma(alterada));
        }
        assertNull(ImagenSegura.formatoPorFirma(new byte[2]));
    }

    @Test
    void lasImagenesSeComparanPorContenidoYNoImprimenSusBytes() {
        Imagen a = new Imagen(new byte[] {1, 2}, "image/png");
        assertEquals(a, new Imagen(new byte[] {1, 2}, "image/png"));
        assertEquals(a.hashCode(), new Imagen(new byte[] {1, 2}, "image/png").hashCode());
        assertNotEquals(a, new Imagen(new byte[] {9}, "image/png"));
        assertNotEquals(a, new Imagen(new byte[] {1, 2}, "image/jpeg"));
        Object otroTipo = "otra cosa";
        assertNotEquals(a, otroTipo);
        assertArrayEquals(new byte[] {1, 2}, a.contenido());
        assertEquals("Imagen[tipo=image/png, bytes=2]", a.toString());
        assertEquals("Imagen[tipo=null, bytes=0]", new Imagen(null, null).toString());
    }
}
