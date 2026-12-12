package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import cl.duoc.gamerevents.backend.Datos;
import cl.duoc.gamerevents.backend.auth.Usuario;
import cl.duoc.gamerevents.backend.evento.Evento;

class EventoVideoTests {

    @Test
    void guardaSoloElIdentificadorDelVideo() {
        Evento evento = Datos.evento(1L);
        Usuario autor = Datos.usuario(2L, "jugador1", "USER", true);
        EventoVideo video = new EventoVideo(evento, autor, "dQw4w9WgXcQ", "Tráiler");
        assertNull(video.getId());
        assertSame(evento, video.getEvento());
        assertSame(autor, video.getUsuario());
        assertEquals("dQw4w9WgXcQ", video.getYoutubeId());
        assertEquals("Tráiler", video.getTitulo());
        assertNotNull(video.getFechaCreacion());
    }
}
