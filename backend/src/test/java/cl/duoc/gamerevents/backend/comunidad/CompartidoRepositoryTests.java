package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import cl.duoc.gamerevents.backend.RepositorioTest;
import cl.duoc.gamerevents.backend.auth.UsuarioRepository;
import cl.duoc.gamerevents.backend.evento.EventoRepository;

@RepositorioTest
class CompartidoRepositoryTests {

    @Autowired
    CompartidoRepository compartidos;
    @Autowired
    EventoRepository eventos;
    @Autowired
    UsuarioRepository usuarios;

    @Test
    void cuentaYListaLosCompartidosRecientes() {
        long antes = compartidos.countByEventoId(1L);
        Compartido nuevo = compartidos.saveAndFlush(new Compartido(eventos.findById(1L).orElseThrow(),
                usuarios.findByUsername("jugador1").orElseThrow(), null));
        assertEquals(antes + 1, compartidos.countByEventoId(1L));
        var pagina = compartidos.findAllByOrderByFechaCreacionDescIdDesc(PageRequest.of(0, 1));
        assertEquals(1, pagina.size());
        assertEquals(nuevo.getId(), pagina.get(0).getId());
    }
}
