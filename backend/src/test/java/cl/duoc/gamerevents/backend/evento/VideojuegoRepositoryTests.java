package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.text.Collator;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import cl.duoc.gamerevents.backend.RepositorioTest;

@RepositorioTest
class VideojuegoRepositoryTests {

    @Autowired
    VideojuegoRepository videojuegos;

    /** El orden alfabético no favorece a ninguna opción. */
    @Test
    void listaTodasLasOpcionesEnOrdenAlfabetico() {
        List<String> nombres = videojuegos.findAllByOrderByNombreAsc().stream().map(Videojuego::getNombre).toList();
        assertEquals(videojuegos.count(), nombres.size());
        assertEquals(nombres.stream().sorted(Collator.getInstance(Locale.forLanguageTag("es-CL"))).toList(), nombres);
    }
}
