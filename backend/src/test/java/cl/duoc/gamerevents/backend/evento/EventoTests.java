package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import cl.duoc.gamerevents.backend.Datos;

class EventoTests {

    @Test
    void entregaSusDatos() {
        Evento e = Datos.evento(1L);
        assertEquals(1L, e.getId());
        assertEquals("Copa Andes", e.getNombre());
        assertEquals("Resumen", e.getResumen());
        assertEquals("Descripción", e.getDescripcion());
        assertEquals(Modalidad.PRESENCIAL, e.getModalidad());
        assertEquals(Datos.INICIO, e.getFechaInicio());
        assertEquals(Datos.INICIO.plusHours(8), e.getFechaFin());
        assertEquals("Chile", e.getPais());
        assertEquals("Santiago", e.getCiudad());
        assertEquals("Av. Siempre Viva 123", e.getDireccion());
        assertEquals("https://example.com/sala", e.getEnlaceAcceso());
        assertEquals("Requisitos", e.getRequisitos());
        assertEquals("Inscripción", e.getInfoInscripcion());
        assertEquals(5000, e.getPrecio());
        assertEquals(100, e.getCupos());
        assertEquals(40, e.getInscritos());
        assertEquals("/img/eventos/copa.svg", e.getImagenPortada());
        assertEquals(Datos.INICIO.minusDays(30), e.getFechaPublicacion());
    }
}
