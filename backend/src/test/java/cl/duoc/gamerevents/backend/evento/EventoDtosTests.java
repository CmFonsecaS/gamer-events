package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import cl.duoc.gamerevents.backend.Datos;
import cl.duoc.gamerevents.backend.evento.EventoDtos.EventoDetalle;
import cl.duoc.gamerevents.backend.evento.EventoDtos.EventoResumen;
import cl.duoc.gamerevents.backend.evento.EventoDtos.Foto;

class EventoDtosTests {

    @Test
    void elResumenCopiaLosDatosDelEvento() {
        assertEquals(new EventoResumen(1L, "Copa Andes", "Resumen", "Valorant", "Torneo", Modalidad.PRESENCIAL,
                Datos.INICIO, "Chile", "Santiago", 5000, 100, 40, "/img/eventos/copa.svg"),
                EventoResumen.de(Datos.evento(1L)));
    }

    @Test
    void elDetalleIncluyeOrganizadorYFotos() {
        EventoDetalle d = EventoDetalle.de(Datos.evento(1L), List.of(
                new FotoInfo(1L, "/img/a.svg", "Del sitio", null), new FotoInfo(2L, null, "Subida", "Ana")));
        assertEquals("Liga Andes", d.organizador().nombre());
        assertEquals("FPS", d.generoVideojuego());
        assertEquals(Datos.INICIO.plusHours(8), d.fechaFin());
        assertEquals(2, d.fotos().size());
    }

    @Test
    void distingueLasFotosSubidasPorUsuarios() {
        assertFalse(Foto.de(new FotoInfo(1L, "/img/a.svg", "Del sitio", null)).subida());
        assertTrue(Foto.de(new FotoInfo(2L, null, "Subida", "Ana")).subida());
    }
}
