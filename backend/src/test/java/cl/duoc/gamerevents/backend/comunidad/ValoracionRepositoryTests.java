package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import cl.duoc.gamerevents.backend.RepositorioTest;
import cl.duoc.gamerevents.backend.auth.UsuarioRepository;

@RepositorioTest
class ValoracionRepositoryTests {

    @Autowired
    ValoracionRepository valoraciones;
    @Autowired
    UsuarioRepository usuarios;

    private void votar(String username, int puntaje) {
        Long id = usuarios.findByUsername(username).orElseThrow().getId();
        valoraciones.saveAndFlush(new Valoracion(new Valoracion.Clave(1L, id), puntaje));
    }

    /** Todos los votos pesan lo mismo, incluido el del moderador. */
    @Test
    void elPromedioDaElMismoPesoACadaVoto() {
        for (String u : new String[] {"jugador1", "jugador2", "jugador3", "moderador"}) {
            votar(u, 1);
        }
        assertEquals(1.0, valoraciones.resumen(1L).promedio(), 0.001);
        votar("jugador2", 5);
        double conVotoDeJugador = valoraciones.resumen(1L).promedio();
        votar("jugador2", 1);
        votar("moderador", 5);
        ResumenValoracion r = valoraciones.resumen(1L);
        assertEquals(conVotoDeJugador, r.promedio(), 0.001);
        assertEquals(2.0, r.promedio(), 0.001);
        assertEquals(4L, r.total());
    }

    @Test
    void sinVotosElPromedioEsNulo() {
        ResumenValoracion r = valoraciones.resumen(99999L);
        assertEquals(0L, r.total());
        assertNull(r.promedio());
    }
}
