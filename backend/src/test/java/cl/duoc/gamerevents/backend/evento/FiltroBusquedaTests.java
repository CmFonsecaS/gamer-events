package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

class FiltroBusquedaTests {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void todosLosFiltrosSonOpcionales() {
        assertEquals(0, validador.validate(new FiltroBusqueda(null, null, null, null, null, null, null)).size());
    }

    @Test
    void rechazaTextosLargosEIdentificadoresNoPositivos() {
        var filtro = new FiltroBusqueda("n".repeat(81), 0L, -1L, "u".repeat(61), null, null, null);
        assertEquals(4, validador.validate(filtro).size());
    }
}
