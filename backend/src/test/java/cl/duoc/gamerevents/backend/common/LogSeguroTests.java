package cl.duoc.gamerevents.backend.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LogSeguroTests {

    @Test
    void reemplazaSaltosDeLineaYCaracteresDeControl() {
        assertEquals("ana__Login exitoso usuario=admin_", LogSeguro.limpiar("ana\r\nLogin exitoso usuario=admin\t"));
    }

    @Test
    void recortaTextosLargosYConservaLosCortos() {
        assertEquals("x".repeat(50) + "...", LogSeguro.limpiar("x".repeat(51)));
        assertEquals("x".repeat(50), LogSeguro.limpiar("x".repeat(50)));
        assertEquals("José Ñandú", LogSeguro.limpiar("José Ñandú"));
    }

    @Test
    void nuloSeRegistraComoTextoVacio() {
        assertEquals("", LogSeguro.limpiar(null));
    }
}
