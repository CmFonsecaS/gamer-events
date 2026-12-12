package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import cl.duoc.gamerevents.backend.Datos;
import cl.duoc.gamerevents.backend.auth.Usuario;
import cl.duoc.gamerevents.backend.evento.Evento;

class ComentarioTests {

    @Test
    void registraEventoAutorTextoYFecha() {
        Evento evento = Datos.evento(1L);
        Usuario autor = Datos.usuario(2L, "jugador1", "USER", true);
        Comentario comentario = new Comentario(evento, autor, "Buen evento");
        assertNull(comentario.getId());
        assertSame(evento, comentario.getEvento());
        assertSame(autor, comentario.getUsuario());
        assertEquals("Buen evento", comentario.getTexto());
        assertNotNull(comentario.getFechaCreacion());
    }
}
