package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import cl.duoc.gamerevents.backend.Datos;
import cl.duoc.gamerevents.backend.auth.Usuario;

class EventoFotoTests {

    @Test
    void unaFotoSubidaGuardaUnaCopiaDeLaImagenYNoTieneUrl() {
        Usuario autor = Datos.usuario(2L, "jugador1", "USER", true);
        byte[] datos = {1, 2};
        EventoFoto f = new EventoFoto(Datos.evento(1L), autor, datos, "image/png", "Mi foto", 4);
        datos[0] = 99;
        assertArrayEquals(new byte[] {1, 2}, (byte[]) ReflectionTestUtils.getField(f, "contenido"));
        assertNull(f.getId());
        assertNull(f.getUrl());
        assertEquals("image/png", f.getTipoContenido());
        assertEquals("Mi foto", f.getDescripcion());
        assertEquals(4, f.getOrden());
        assertSame(autor, f.getUsuario());
        assertNotNull(f.getFechaCreacion());
    }
}
