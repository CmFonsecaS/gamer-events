package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LimiteAlcanzadoExceptionTests {

    @Test
    void conservaElMensajeParaElUsuario() {
        assertEquals("Máximo de fotos.", new LimiteAlcanzadoException("Máximo de fotos.").getMessage());
    }
}
