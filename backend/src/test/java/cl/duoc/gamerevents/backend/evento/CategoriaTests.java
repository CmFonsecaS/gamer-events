package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import cl.duoc.gamerevents.backend.Datos;

class CategoriaTests {

    @Test
    void entregaSusDatos() {
        Categoria c = Datos.evento(1L).getCategoria();
        assertEquals(2L, c.getId());
        assertEquals("Torneo", c.getNombre());
    }
}
