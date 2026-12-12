package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.text.Collator;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import cl.duoc.gamerevents.backend.RepositorioTest;

@RepositorioTest
class CategoriaRepositoryTests {

    @Autowired
    CategoriaRepository categorias;

    /** El orden alfabético no favorece a ninguna opción. */
    @Test
    void listaTodasLasOpcionesEnOrdenAlfabetico() {
        List<String> nombres = categorias.findAllByOrderByNombreAsc().stream().map(Categoria::getNombre).toList();
        assertEquals(categorias.count(), nombres.size());
        assertEquals(nombres.stream().sorted(Collator.getInstance(Locale.forLanguageTag("es-CL"))).toList(), nombres);
    }
}
