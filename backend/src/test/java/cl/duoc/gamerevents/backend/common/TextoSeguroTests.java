package cl.duoc.gamerevents.backend.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import cl.duoc.gamerevents.backend.comunidad.SolicitudInvalidaException;

class TextoSeguroTests {

    @Test
    void quitaCaracteresDeControl() {
        assertEquals("a b", TextoSeguro.limpiar(" a\nb\u0000 ", false));
        assertEquals("a\n\nb", TextoSeguro.limpiar("a\r\n\r\n\r\n\r\nb\u0007", true));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  ", "\u0000"})
    void rechazaTextosVacios(String texto) {
        assertThrows(SolicitudInvalidaException.class, () -> TextoSeguro.limpiar(texto, false));
    }

    @Test
    void elTextoOpcionalVacioEsNull() {
        assertNull(TextoSeguro.opcional(null));
        assertNull(TextoSeguro.opcional(" "));
        assertEquals("hola", TextoSeguro.opcional(" hola "));
    }

    @Test
    void aceptaEnlacesWeb() {
        assertNull(TextoSeguro.enlace(null));
        assertNull(TextoSeguro.enlace(""));
        assertEquals("https://a.example/x", TextoSeguro.enlace(" https://a.example/x "));
        assertEquals("http://a.example", TextoSeguro.enlace("http://a.example"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"javascript:alert(1)", "ftp://a.example", "https://", "https:///x", "https://u:p@a.example",
            "http://a b", "a.example"})
    void rechazaOtrosEnlaces(String url) {
        assertThrows(SolicitudInvalidaException.class, () -> TextoSeguro.enlace(url));
    }
}
