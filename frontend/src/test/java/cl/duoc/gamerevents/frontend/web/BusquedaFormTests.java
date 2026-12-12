package cl.duoc.gamerevents.frontend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

class BusquedaFormTests {

    private static final LocalDate DIA = LocalDate.of(2026, 12, 18);

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();
    private final BusquedaForm form = new BusquedaForm();

    @Test
    void todosLosFiltrosSonOpcionales() {
        assertTrue(validador.validate(form).isEmpty());
    }

    @Test
    void conservaLosFiltrosElegidos() {
        form.setNombre("copa");
        form.setVideojuego(1L);
        form.setCategoria(2L);
        form.setUbicacion("Perú");
        form.setDesde(DIA);
        form.setHasta(DIA);
        form.setModalidad("ONLINE");
        assertTrue(validador.validate(form).isEmpty());
        assertEquals("copa", form.getNombre());
        assertEquals(1L, form.getVideojuego());
        assertEquals(2L, form.getCategoria());
        assertEquals("Perú", form.getUbicacion());
        assertEquals(DIA, form.getDesde());
        assertEquals(DIA, form.getHasta());
        assertEquals("ONLINE", form.getModalidad());
    }

    @Test
    void rechazaValoresFueraDeRango() {
        form.setNombre("n".repeat(81));
        form.setUbicacion("u".repeat(61));
        form.setVideojuego(0L);
        form.setCategoria(-1L);
        form.setModalidad("OTRA");
        assertEquals(5, validador.validate(form).size());
    }

    @Test
    void modalidadVaciaSignificaCualquiera() {
        form.setModalidad(" ");
        assertNull(form.getModalidad());
        form.setModalidad(null);
        assertNull(form.getModalidad());
    }

    @Test
    void elRangoDeFechasDebeSerCoherente() {
        form.setDesde(DIA);
        assertTrue(form.isRangoFechasValido());
        form.setHasta(DIA.plusDays(1));
        assertTrue(form.isRangoFechasValido());
        form.setHasta(DIA.minusDays(1));
        assertFalse(form.isRangoFechasValido());
    }
}
