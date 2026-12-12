package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SolicitudInvalidaExceptionTests {

    @Test
    void conservaElMensajeParaElUsuario() {
        assertEquals("Falta el texto.", new SolicitudInvalidaException("Falta el texto.").getMessage());
    }
}
