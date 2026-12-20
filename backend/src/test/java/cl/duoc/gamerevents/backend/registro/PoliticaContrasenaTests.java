package cl.duoc.gamerevents.backend.registro;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import cl.duoc.gamerevents.backend.comunidad.SolicitudInvalidaException;

class PoliticaContrasenaTests {

    @ParameterizedTest
    @ValueSource(strings = {"Corta#1", "todominuscula#1", "TODOMAYUSCULA#1", "SinNumeros##", "SinSimbolo123",
            "Xx-Ana.Perez-1", "Correo#Anita99", "Ññññññññññññññññññññññññññññññññññññññ#1"})
    void rechazaContrasenasDebiles(String password) {
        assertThrows(SolicitudInvalidaException.class,
                () -> PoliticaContrasena.exigir(password, "ana.perez", "anita99@example.com"));
    }

    @Test
    void aceptaUnaContrasenaSegura() {
        assertDoesNotThrow(() -> PoliticaContrasena.exigir("Torneo#Final27", "ana.perez", "anita99@example.com"));
        // Un correo de una o dos letras no bloquea casi cualquier contraseña.
        assertDoesNotThrow(() -> PoliticaContrasena.exigir("Torneo#Final27", "ana.perez", "fi@example.com"));
    }
}
