package cl.duoc.gamerevents.frontend.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BackendNoDisponibleExceptionTests {

    @Test
    void conservaMensajeYCausa() {
        Exception causa = new IllegalStateException("x");
        BackendNoDisponibleException e = new BackendNoDisponibleException("Backend no disponible", causa);
        assertEquals("Backend no disponible", e.getMessage());
        assertEquals(causa, e.getCause());
    }
}
