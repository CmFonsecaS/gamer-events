package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class FotoInfoTests {

    @Test
    void conservaLosDatosDeLaFoto() {
        FotoInfo f = new FotoInfo(1L, "/img/a.svg", "Foto", null);
        assertEquals(1L, f.id());
        assertEquals("/img/a.svg", f.url());
        assertEquals("Foto", f.descripcion());
        assertNull(f.autor());
    }
}
