package cl.duoc.gamerevents.frontend.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SesionExpiradaExceptionTests {

    @Test
    void usaUnMensajeFijo() {
        assertEquals("La sesión expiró", new SesionExpiradaException().getMessage());
    }
}
