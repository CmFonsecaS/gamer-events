package cl.duoc.gamerevents.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import cl.duoc.gamerevents.backend.Datos;

class SesionTests {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 20, 10, 0);

    @Test
    void estaVigenteHastaQueVenceOSeRevoca() {
        Usuario ana = Datos.usuario(1L, "ana", "USER", true);
        Sesion s = new Sesion("id", ana, "hash", AHORA, AHORA.plusHours(8));
        assertSame(ana, s.getUsuario());
        assertEquals("id", s.getId());
        assertTrue(s.vigente(AHORA));
        assertFalse(s.vigente(AHORA.plusHours(8)));
        s.rotar("otro");
        assertEquals("otro", s.getRefreshHash());
        s.revocar();
        assertFalse(s.vigente(AHORA));
    }
}
