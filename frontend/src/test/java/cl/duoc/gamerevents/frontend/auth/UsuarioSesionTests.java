package cl.duoc.gamerevents.frontend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class UsuarioSesionTests {

    private static UsuarioSesion sesion(Instant vence) {
        return new UsuarioSesion("ana", "Ana", "USER", "jwt-secreto", vence, "r");
    }

    @Test
    void sabeSiElTokenVencio() {
        assertFalse(sesion(Instant.now().plusSeconds(60)).tokenVencido());
        assertTrue(sesion(Instant.now().minusSeconds(1)).tokenVencido());
    }

    @Test
    void seRenuevaPocoAntesDeVencer() {
        assertFalse(sesion(Instant.now().plusSeconds(600)).porVencer());
        assertTrue(sesion(Instant.now().plusSeconds(60)).porVencer());
    }

    /** El límite de una sesión por cuenta compara usuarios, no tokens. */
    @Test
    void dosSesionesDelMismoUsuarioSonIguales() {
        UsuarioSesion a = sesion(Instant.now());
        assertEquals(a, new UsuarioSesion("ana", "Otra", "ADMIN", "x", Instant.now(), "y"));
        assertEquals(a.hashCode(), sesion(Instant.now().plusSeconds(5)).hashCode());
        assertNotEquals(a, new UsuarioSesion("benja", "Ana", "USER", "jwt-secreto", Instant.now(), "r"));
        Object otroTipo = "ana";
        assertNotEquals(a, otroTipo);
    }

    @Test
    void elTokenNoApareceAlImprimirLaSesion() {
        assertEquals("UsuarioSesion[username=ana, rol=USER, token=****]", sesion(Instant.now()).toString());
    }
}
