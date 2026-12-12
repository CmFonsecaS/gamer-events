package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SinPermisoExceptionTests {

    @Test
    void noIndicaElMotivoNiAQuienPerteneceElRecurso() {
        assertEquals("No tienes permiso para realizar esta acción.", new SinPermisoException().getMessage());
    }
}
