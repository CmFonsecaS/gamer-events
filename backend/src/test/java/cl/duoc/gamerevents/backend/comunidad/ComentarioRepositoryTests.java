package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import cl.duoc.gamerevents.backend.RepositorioTest;
import cl.duoc.gamerevents.backend.auth.UsuarioRepository;
import cl.duoc.gamerevents.backend.evento.EventoRepository;

@RepositorioTest
class ComentarioRepositoryTests {

    @Autowired
    ComentarioRepository comentarios;
    @Autowired
    EventoRepository eventos;
    @Autowired
    UsuarioRepository usuarios;

    @Test
    void listaPrimeroElMasRecienteYSoloDelEvento() {
        var evento = eventos.findById(1L).orElseThrow();
        var autor = usuarios.findByUsername("jugador1").orElseThrow();
        Comentario primero = comentarios.saveAndFlush(new Comentario(evento, autor, "Primero"));
        Comentario segundo = comentarios.saveAndFlush(new Comentario(evento, autor, "Segundo 🎮"));
        List<Comentario> lista = comentarios.findByEventoIdOrderByFechaCreacionDescIdDesc(1L);
        assertEquals(List.of(segundo.getId(), primero.getId()),
                lista.stream().limit(2).map(Comentario::getId).toList());
        assertTrue(lista.stream().allMatch(c -> c.getEvento().getId() == 1L));
        assertTrue(comentarios.findByEventoIdOrderByFechaCreacionDescIdDesc(99999L).isEmpty());
    }
}
