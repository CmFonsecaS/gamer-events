package cl.duoc.gamerevents.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import cl.duoc.gamerevents.backend.RepositorioTest;

@RepositorioTest
class SesionRepositoryTests {

    private static final String ID = "00000000-0000-0000-0000-000000000001";

    @Autowired
    SesionRepository sesiones;

    @Autowired
    UsuarioRepository usuarios;

    private Usuario abrir(LocalDateTime expira) {
        Usuario u = usuarios.findByUsername("jugador3").orElseThrow();
        sesiones.saveAndFlush(new Sesion(ID, u, "a".repeat(64), LocalDateTime.now(), expira));
        return u;
    }

    @Test
    void unaSesionVigenteSoloValeParaSuUsuarioYHastaRevocarla() {
        LocalDateTime ahora = LocalDateTime.now();
        Usuario u = abrir(ahora.plusHours(1));
        assertEquals(1, sesiones.contarVigentes(ID, "jugador3", ahora));
        assertEquals(0, sesiones.contarVigentes(ID, "jugador1", ahora));
        assertEquals(0, sesiones.contarVigentes(ID, "jugador3", ahora.plusHours(2)));
        assertTrue(sesiones.findParaActualizar(ID).isPresent());
        assertTrue(sesiones.revocarTodas(u.getId()) >= 1);
        assertEquals(0, sesiones.contarVigentes(ID, "jugador3", ahora));
    }

    @Test
    void eliminaLasVencidasDelUsuario() {
        Usuario u = abrir(LocalDateTime.now().minusHours(1));
        assertTrue(sesiones.eliminarVencidas(u.getId(), LocalDateTime.now()) >= 1);
        assertEquals(0, sesiones.eliminarVencidas(u.getId(), LocalDateTime.now()));
    }
}
