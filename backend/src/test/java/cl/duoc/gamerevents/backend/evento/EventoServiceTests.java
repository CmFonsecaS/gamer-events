package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import cl.duoc.gamerevents.backend.Datos;
import cl.duoc.gamerevents.backend.evento.EventoDtos.Filtros;
import cl.duoc.gamerevents.backend.evento.EventoDtos.Inicio;
import cl.duoc.gamerevents.backend.evento.EventoDtos.Opcion;

class EventoServiceTests {

    private final EventoRepository eventos = mock(EventoRepository.class);
    private final VideojuegoRepository videojuegos = mock(VideojuegoRepository.class);
    private final CategoriaRepository categorias = mock(CategoriaRepository.class);
    private final EventoFotoRepository fotos = mock(EventoFotoRepository.class);
    private final EventoService service = new EventoService(eventos, videojuegos, categorias, fotos);

    @Test
    void inicioReuneProximosDestacadosRecientesYPopulares() {
        when(eventos.findByFechaFinAfterOrderByFechaInicioAsc(any(), any())).thenReturn(List.of(Datos.evento(3L)));
        when(eventos.findByDestacadoTrueAndFechaFinAfterOrderByFechaInicioAsc(any(), any()))
                .thenReturn(List.of(Datos.evento(4L)));
        when(eventos.findAllByOrderByFechaPublicacionDesc(any())).thenReturn(List.of(Datos.evento(1L)));
        when(eventos.findAllByOrderByInscritosDesc(any())).thenReturn(List.of(Datos.evento(2L)));
        Inicio inicio = service.inicio();
        assertEquals(3L, inicio.proximos().get(0).id());
        assertEquals(4L, inicio.destacados().get(0).id());
        assertEquals(1L, inicio.recientes().get(0).id());
        assertEquals(2L, inicio.populares().get(0).id());
    }

    @Test
    void laPortadaEsLaPrimeraFotoDelAutor() {
        FotoContenido foto = new FotoContenido(new byte[] {7}, "image/png");
        when(fotos.findPortada(eq(1L), any())).thenReturn(List.of(foto));
        assertEquals(Optional.of(foto), service.portada(1L));
        assertTrue(service.portada(2L).isEmpty());
    }

    /** El orden depende solo de la fecha: ningún país, juego u organizador aparece primero por preferencia. */
    @Test
    void laBusquedaSeOrdenaPorFechaYLimitaLosResultados() {
        when(eventos.findAll(ArgumentMatchers.<Specification<Evento>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(Datos.evento(1L))));
        assertEquals(1, service.buscar(new FiltroBusqueda(null, null, null, null, null, null, null)).size());
        ArgumentCaptor<Pageable> pagina = ArgumentCaptor.forClass(Pageable.class);
        verify(eventos).findAll(ArgumentMatchers.<Specification<Evento>>any(), pagina.capture());
        assertEquals("fechaInicio: ASC", pagina.getValue().getSort().toString());
        assertEquals(50, pagina.getValue().getPageSize());
    }

    @Test
    void detalleConSusFotos() {
        when(eventos.findWithDetalleById(1L)).thenReturn(Optional.of(Datos.evento(1L)));
        when(fotos.findInfoByEventoId(1L)).thenReturn(List.of(new FotoInfo(5L, "/img/a.svg", "Foto", null)));
        assertEquals(5L, service.detalle(1L).orElseThrow().fotos().get(0).id());
    }

    @Test
    void detalleInexistenteNoBuscaFotos() {
        when(eventos.findWithDetalleById(9L)).thenReturn(Optional.empty());
        assertTrue(service.detalle(9L).isEmpty());
        verify(fotos, never()).findInfoByEventoId(anyLong());
    }

    @Test
    void filtrosConTodasLasOpciones() {
        when(videojuegos.findAllByOrderByNombreAsc()).thenReturn(List.of(Datos.evento(1L).getVideojuego()));
        when(categorias.findAllByOrderByNombreAsc()).thenReturn(List.of(Datos.evento(1L).getCategoria()));
        when(eventos.findPaises()).thenReturn(List.of("Chile", "Perú"));
        when(eventos.findCiudades()).thenReturn(List.of("Lima", "Santiago"));
        assertEquals(new Filtros(List.of(new Opcion(1L, "Valorant")), List.of(new Opcion(2L, "Torneo")),
                List.of("Chile", "Perú"), List.of("Lima", "Santiago"),
                List.of(Modalidad.PRESENCIAL, Modalidad.ONLINE)), service.filtros());
    }
}
