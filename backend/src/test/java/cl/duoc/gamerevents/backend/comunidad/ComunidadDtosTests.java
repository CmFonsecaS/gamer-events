package cl.duoc.gamerevents.backend.comunidad;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.NuevaValoracion;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.NuevoComentario;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.NuevoCompartido;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.NuevoVideo;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

class ComunidadDtosTests {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    private int errores(Object dto) {
        return validador.validate(dto).size();
    }

    /** Las notas bajas y altas se aceptan por igual; solo se rechaza lo que está fuera de 1 a 5. */
    @ParameterizedTest
    @CsvSource({"1,0", "2,0", "3,0", "4,0", "5,0", "0,1", "6,1", "-1,1", ",1"})
    void valoracionDeUnoACinco(Integer puntaje, int esperados) {
        assertEquals(esperados, errores(new NuevaValoracion(puntaje)));
    }

    @Test
    void comentarioObligatorioDeHasta500Caracteres() {
        assertEquals(0, errores(new NuevoComentario("a".repeat(500))));
        assertEquals(1, errores(new NuevoComentario("a".repeat(501))));
        assertEquals(1, errores(new NuevoComentario("   ")));
    }

    @Test
    void videoExigeEnlaceYTitulo() {
        assertEquals(0, errores(new NuevoVideo("https://youtu.be/dQw4w9WgXcQ", "Tráiler")));
        assertEquals(2, errores(new NuevoVideo("", "")));
        assertEquals(2, errores(new NuevoVideo("u".repeat(201), "t".repeat(101))));
    }

    @Test
    void elMensajeAlCompartirEsOpcional() {
        assertEquals(0, errores(new NuevoCompartido(null)));
        assertEquals(1, errores(new NuevoCompartido("m".repeat(281))));
    }
}
