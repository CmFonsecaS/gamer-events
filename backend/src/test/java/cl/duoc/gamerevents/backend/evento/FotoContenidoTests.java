package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class FotoContenidoTests {

    @Test
    void seComparaPorContenidoYTipo() {
        FotoContenido a = new FotoContenido(new byte[] {1, 2}, "image/png");
        FotoContenido igual = new FotoContenido(new byte[] {1, 2}, "image/png");
        assertEquals(a, igual);
        assertEquals(a.hashCode(), igual.hashCode());
        assertNotEquals(a, new FotoContenido(new byte[] {9}, "image/png"));
        assertNotEquals(a, new FotoContenido(new byte[] {1, 2}, "image/jpeg"));
        Object otroTipo = "otra cosa";
        assertNotEquals(a, otroTipo);
    }

    @Test
    void alImprimirseSoloMuestraElTamano() {
        assertEquals("FotoContenido[tipo=image/png, bytes=2]",
                new FotoContenido(new byte[] {1, 2}, "image/png").toString());
        assertEquals("FotoContenido[tipo=null, bytes=0]", new FotoContenido(null, null).toString());
    }
}
