package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class NoEncontradoExceptionTests {

    @Test
    void usaUnMensajeGenerico() {
        assertEquals("Recurso no encontrado.", new NoEncontradoException().getMessage());
    }
}
