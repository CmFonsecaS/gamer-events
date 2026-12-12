package cl.duoc.gamerevents.frontend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class UsuarioSesionTests {

    private static UsuarioSesion sesion(Instant vence) {
        return new UsuarioSesion("ana", "Ana", "USER", "jwt-secreto", vence);
    }

    @Test
    void sabeSiElTokenVencio() {
        assertFalse(sesion(Instant.now().plusSeconds(60)).tokenVencido());
        assertTrue(sesion(Instant.now().minusSeconds(1)).tokenVencido());
    }

    @Test
    void elTokenNoApareceAlImprimirLaSesion() {
        assertEquals("UsuarioSesion[username=ana, rol=USER, token=****]", sesion(Instant.now()).toString());
    }
}
