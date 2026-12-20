package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import cl.duoc.gamerevents.backend.Datos;
import cl.duoc.gamerevents.backend.comunidad.NoEncontradoException;
import cl.duoc.gamerevents.backend.evento.EventoDtos.EventoDetalle;
import cl.duoc.gamerevents.backend.evento.EventoDtos.EventoResumen;
import cl.duoc.gamerevents.backend.evento.EventoDtos.Filtros;
import cl.duoc.gamerevents.backend.evento.EventoDtos.Inicio;

class EventoControllerTests {

    private final EventoService service = mock(EventoService.class);
    private final EventoController controller = new EventoController(service);

    @Test
    void entregaInicioFiltrosYBusqueda() {
        Inicio inicio = new Inicio(List.of(), List.of(), List.of(), List.of());
        Filtros filtros = new Filtros(List.of(), List.of(), List.of(), List.of(), List.of());
        FiltroBusqueda filtro = new FiltroBusqueda("copa", null, null, null, null, null, null);
        List<EventoResumen> encontrados = List.of(EventoResumen.de(Datos.evento(1L)));
        when(service.inicio()).thenReturn(inicio);
        when(service.filtros()).thenReturn(filtros);
        when(service.buscar(filtro)).thenReturn(encontrados);
        assertSame(inicio, controller.inicio());
        assertSame(filtros, controller.filtros());
        assertSame(encontrados, controller.buscar(filtro));
    }

    @Test
    void portadaDelEvento() {
        when(service.portada(1L)).thenReturn(Optional.of(new FotoContenido(new byte[] {7}, "image/png")));
        when(service.portada(2L)).thenReturn(Optional.empty());
        assertEquals(MediaType.IMAGE_PNG, controller.portada(1L).getHeaders().getContentType());
        assertThrows(NoEncontradoException.class, () -> controller.portada(2L));
    }

    @Test
    void detalleExistenteEInexistente() {
        EventoDetalle detalle = EventoDetalle.de(Datos.evento(1L), List.of());
        when(service.detalle(1L)).thenReturn(Optional.of(detalle));
        when(service.detalle(2L)).thenReturn(Optional.empty());
        assertSame(detalle, controller.detalle(1L).getBody());
        assertEquals(HttpStatus.NOT_FOUND, controller.detalle(2L).getStatusCode());
    }
}
