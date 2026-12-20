package cl.duoc.gamerevents.frontend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanWrapperImpl;

import cl.duoc.gamerevents.frontend.api.ApiModels.Expositor;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevoEvento;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

class EventoFormTests {

    private static final LocalDateTime INICIO = LocalDateTime.now().plusDays(5);

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    static EventoForm completo() {
        EventoForm f = new EventoForm();
        Object[][] datos = {{"nombre", "Copa"}, {"resumen", "R"}, {"descripcion", "D"}, {"videojuego", 1L},
                {"categoria", 2L}, {"modalidad", "PRESENCIAL"}, {"fechaInicio", INICIO},
                {"fechaFin", INICIO.plusHours(2)}, {"pais", "Chile"}, {"ciudad", "Talca"}, {"direccion", "Calle 1"},
                {"enlaceAcceso", ""}, {"requisitos", "Q"}, {"infoInscripcion", "I"}, {"precio", 0}, {"cupos", 10},
                {"estacionamiento", true}, {"locomocionColectiva", true}, {"comida", false}, {"alojamiento", false},
                {"detalleServicios", "Metro"}, {"organizadorNombre", "Club"},
                {"organizadorEmail", "club@example.com"}, {"organizadorSitio", ""},
                {"expositores", "Kiri - La final\n\n Ana Pérez - Redstone - nivel 2 "}, {"videoUrl", ""}};
        BeanWrapperImpl b = new BeanWrapperImpl(f);
        for (Object[] d : datos) {
            b.setPropertyValue((String) d[0], d[1]);
            assertEquals(d[1], b.getPropertyValue((String) d[0]));
        }
        return f;
    }

    private int errores(EventoForm f) {
        return validador.validate(f).size();
    }

    @Test
    void unFormularioCompletoSeConvierteEnSolicitud() {
        EventoForm f = completo();
        assertEquals(0, errores(f));
        NuevoEvento e = f.comoSolicitud();
        assertEquals(List.of(new Expositor("Kiri", "La final"), new Expositor("Ana Pérez", "Redstone - nivel 2")),
                e.expositores());
        assertTrue(e.servicios().estacionamiento());
        assertEquals("Club", e.organizador().nombre());
        f.setExpositores(null);
        assertTrue(f.comoSolicitud().expositores().isEmpty());
    }

    @Test
    void validaFechasYLugar() {
        EventoForm f = completo();
        f.setFechaFin(INICIO.minusHours(1));
        assertEquals(1, errores(f));
        f.setFechaFin(null);
        assertTrue(f.isRangoFechasValido());
        f.setFechaInicio(null);
        assertTrue(f.isRangoFechasValido());
        f.setDireccion(" ");
        assertFalse(f.isLugarValido());
        f.setDireccion(null);
        assertFalse(f.isLugarValido());
        f.setModalidad("ONLINE");
        assertFalse(f.isLugarValido());
        f.setEnlaceAcceso("https://a.example");
        assertTrue(f.isLugarValido());
        f.setModalidad(null);
        assertTrue(f.isLugarValido());
    }

    @Test
    void validaLosExpositores() {
        EventoForm f = completo();
        for (String malo : List.of("Sin tema", " - Sin nombre", "x".repeat(101) + " - T", "N - " + "x".repeat(151),
                "N - T\n".repeat(11))) {
            f.setExpositores(malo);
            assertFalse(f.isExpositoresValidos(), malo);
        }
    }
}
