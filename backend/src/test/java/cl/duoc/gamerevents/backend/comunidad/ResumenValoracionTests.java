package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ResumenValoracionTests {

    @Test
    void conservaPromedioYTotal() {
        ResumenValoracion r = new ResumenValoracion(4.5, 2L);
        assertEquals(4.5, r.promedio());
        assertEquals(2L, r.total());
    }

    /** Sin votos no se inventa un promedio de 0 estrellas, que perjudicaría a los eventos nuevos. */
    @Test
    void sinValoracionesElPromedioEsNulo() {
        assertNull(new ResumenValoracion(null, 0L).promedio());
    }
}
