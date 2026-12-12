package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import cl.duoc.gamerevents.backend.RepositorioTest;
import cl.duoc.gamerevents.backend.auth.UsuarioRepository;

@RepositorioTest
class EventoFotoRepositoryTests {

    @Autowired
    EventoFotoRepository fotos;
    @Autowired
    EventoRepository eventos;
    @Autowired
    UsuarioRepository usuarios;

    @Test
    void guardaYRecuperaUnaFotoSubida() {
        long antes = fotos.countByEventoId(1L);
        int orden = fotos.maxOrden(1L) + 1;
        EventoFoto nueva = fotos.saveAndFlush(new EventoFoto(eventos.findById(1L).orElseThrow(),
                usuarios.findByUsername("jugador1").orElseThrow(), new byte[] {1, 2}, "image/png", "Prueba", orden));
        assertEquals(antes + 1, fotos.countByEventoId(1L));
        assertEquals(orden, fotos.maxOrden(1L));
        assertArrayEquals(new byte[] {1, 2}, fotos.findContenido(1L, nueva.getId()).orElseThrow().contenido());
        var lista = fotos.findInfoByEventoId(1L);
        assertEquals(nueva.getId(), lista.get(lista.size() - 1).id());
        // Una foto no se puede pedir a través de otro evento.
        assertTrue(fotos.findContenido(2L, nueva.getId()).isEmpty());
    }

    @Test
    void eventoSinFotos() {
        assertEquals(0, fotos.maxOrden(99999L));
        assertTrue(fotos.findInfoByEventoId(99999L).isEmpty());
    }
}
