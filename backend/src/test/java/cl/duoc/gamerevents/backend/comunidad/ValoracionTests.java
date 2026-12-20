package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class ValoracionTests {

    @Test
    void elPuntajeSePuedeCambiar() {
        Valoracion.Clave clave = new Valoracion.Clave(1L, 2L);
        Valoracion v = new Valoracion(clave, 3);
        assertEquals(3, v.getPuntaje());
        v.cambiarPuntaje(5);
        assertEquals(5, v.getPuntaje());
        assertEquals(clave, v.getClave());
    }

    @Test
    void laClaveEsLaCombinacionDeEventoYUsuario() {
        Valoracion.Clave clave = new Valoracion.Clave(1L, 2L);
        Valoracion.Clave igual = new Valoracion.Clave(1L, 2L);
        assertEquals(1L, clave.getEventoId());
        assertEquals(2L, clave.getUsuarioId());
        assertEquals(clave, igual);
        assertEquals(clave.hashCode(), igual.hashCode());
        assertNotEquals(clave, new Valoracion.Clave(9L, 2L));
        assertNotEquals(clave, new Valoracion.Clave(1L, 9L));
        Object otroTipo = "otra cosa";
        assertNotEquals(clave, otroTipo);
    }
}
