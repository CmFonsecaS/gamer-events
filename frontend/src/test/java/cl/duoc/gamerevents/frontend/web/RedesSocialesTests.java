package cl.duoc.gamerevents.frontend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import cl.duoc.gamerevents.frontend.web.RedesSociales.Red;

class RedesSocialesTests {

    @ParameterizedTest
    @ValueSource(strings = {"https://gamer.example", "https://gamer.example/"})
    void armaLaDireccionDelEvento(String base) {
        assertEquals("https://gamer.example/eventos/7", new RedesSociales(base).urlEvento(7));
    }

    @Test
    void ofreceCincoRedesConLosValoresCodificados() {
        List<Red> redes = new RedesSociales("https://gamer.example").enlaces(7, "Copa & <Ñandú>");
        assertEquals(List.of("WhatsApp", "X", "Facebook", "LinkedIn", "Telegram"),
                redes.stream().map(Red::nombre).toList());
        for (Red red : redes) {
            assertTrue(red.url().startsWith("https://"));
            assertTrue(red.url().contains("https%3A%2F%2Fgamer.example%2Feventos%2F7"), red.nombre());
            assertFalse(red.url().contains("<"));
            assertTrue(red.clase().startsWith("red--"));
        }
        assertTrue(redes.get(0).url().contains("Copa%20%26%20%3C%C3%91and%C3%BA%3E"));
    }
}
