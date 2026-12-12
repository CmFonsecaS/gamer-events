package cl.duoc.gamerevents.frontend.api;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AccionRechazadaExceptionTests {

    @Test
    void conservaElMensajeParaElUsuario() {
        assertEquals("Máximo de fotos.", new AccionRechazadaException("Máximo de fotos.").getMessage());
    }
}
