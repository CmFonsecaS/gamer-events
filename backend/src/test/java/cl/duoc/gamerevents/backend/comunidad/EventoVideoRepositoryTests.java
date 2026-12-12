package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import cl.duoc.gamerevents.backend.RepositorioTest;
import cl.duoc.gamerevents.backend.auth.UsuarioRepository;
import cl.duoc.gamerevents.backend.evento.EventoRepository;

@RepositorioTest
class EventoVideoRepositoryTests {

    @Autowired
    EventoVideoRepository videos;
    @Autowired
    EventoRepository eventos;
    @Autowired
    UsuarioRepository usuarios;

    @Test
    void cuentaYListaEnOrdenDeLlegada() {
        long antes = videos.countByEventoId(1L);
        EventoVideo nuevo = videos.saveAndFlush(new EventoVideo(eventos.findById(1L).orElseThrow(),
                usuarios.findByUsername("jugador2").orElseThrow(), "jNQXAC9IVRw", "Prueba"));
        var lista = videos.findByEventoIdOrderByIdAsc(1L);
        assertEquals(antes + 1, videos.countByEventoId(1L));
        assertEquals(antes + 1, lista.size());
        assertEquals(nuevo.getId(), lista.get(lista.size() - 1).getId());
    }
}
