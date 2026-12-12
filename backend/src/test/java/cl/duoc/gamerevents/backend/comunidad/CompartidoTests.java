package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import cl.duoc.gamerevents.backend.Datos;
import cl.duoc.gamerevents.backend.auth.Usuario;
import cl.duoc.gamerevents.backend.evento.Evento;

class CompartidoTests {

    @Test
    void registraEventoAutorMensajeYFecha() {
        Evento evento = Datos.evento(1L);
        Usuario autor = Datos.usuario(2L, "jugador1", "USER", true);
        Compartido compartido = new Compartido(evento, autor, "¿Quién va?");
        assertNull(compartido.getId());
        assertSame(evento, compartido.getEvento());
        assertSame(autor, compartido.getUsuario());
        assertEquals("¿Quién va?", compartido.getMensaje());
        assertNotNull(compartido.getFechaCreacion());
    }
}
