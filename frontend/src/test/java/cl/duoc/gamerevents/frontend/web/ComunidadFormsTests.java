package cl.duoc.gamerevents.frontend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import cl.duoc.gamerevents.frontend.web.ComunidadForms.ComentarioForm;
import cl.duoc.gamerevents.frontend.web.ComunidadForms.CompartirForm;
import cl.duoc.gamerevents.frontend.web.ComunidadForms.FotoForm;
import cl.duoc.gamerevents.frontend.web.ComunidadForms.ValoracionForm;
import cl.duoc.gamerevents.frontend.web.ComunidadForms.VideoForm;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

class ComunidadFormsTests {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    private int errores(Object form) {
        return validador.validate(form).size();
    }

    @ParameterizedTest
    @CsvSource({"1,0", "3,0", "5,0", "0,1", "6,1", ",1"})
    void valoracionDeUnoACinco(Integer puntaje, int esperados) {
        assertEquals(esperados, errores(new ValoracionForm(puntaje)));
    }

    @Test
    void camposObligatorios() {
        assertEquals(0, errores(new ComentarioForm("Hola")));
        assertEquals(1, errores(new ComentarioForm(" ")));
        assertEquals(0, errores(new FotoForm("Mi foto")));
        assertEquals(1, errores(new FotoForm(null)));
        assertEquals(0, errores(new VideoForm("https://youtu.be/dQw4w9WgXcQ", "Tráiler")));
        assertEquals(2, errores(new VideoForm("", "")));
        assertEquals(0, errores(new CompartirForm(null)));
    }

    @Test
    void largosMaximos() {
        assertEquals(1, errores(new ComentarioForm("c".repeat(501))));
        assertEquals(1, errores(new FotoForm("d".repeat(151))));
        assertEquals(2, errores(new VideoForm("u".repeat(201), "t".repeat(101))));
        assertEquals(1, errores(new CompartirForm("m".repeat(281))));
    }
}
