package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import cl.duoc.gamerevents.backend.Datos;

class VideojuegoTests {

    @Test
    void entregaSusDatos() {
        Videojuego v = Datos.evento(1L).getVideojuego();
        assertEquals(1L, v.getId());
        assertEquals("Valorant", v.getNombre());
        assertEquals("FPS", v.getGenero());
    }
}
