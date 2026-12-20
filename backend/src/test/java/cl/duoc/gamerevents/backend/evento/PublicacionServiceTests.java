package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import cl.duoc.gamerevents.backend.Datos;
import cl.duoc.gamerevents.backend.auth.Usuario;
import cl.duoc.gamerevents.backend.auth.UsuarioActual;
import cl.duoc.gamerevents.backend.comunidad.LimiteAlcanzadoException;
import cl.duoc.gamerevents.backend.comunidad.NoEncontradoException;
import cl.duoc.gamerevents.backend.comunidad.SinPermisoException;
import cl.duoc.gamerevents.backend.comunidad.SolicitudInvalidaException;
import cl.duoc.gamerevents.backend.evento.PublicacionDtos.NuevoEvento;
import cl.duoc.gamerevents.backend.evento.PublicacionDtos.NuevoOrganizador;

class PublicacionServiceTests {

    private static final LocalDateTime INICIO = LocalDateTime.now().plusDays(10);

    private final UsuarioActual actual = mock(UsuarioActual.class);
    private final EventoRepository eventos = mock(EventoRepository.class);
    private final VideojuegoRepository juegos = mock(VideojuegoRepository.class);
    private final CategoriaRepository categorias = mock(CategoriaRepository.class);
    private final OrganizadorRepository organizadores = mock(OrganizadorRepository.class);
    private final PublicacionService service =
            new PublicacionService(actual, eventos, juegos, categorias, organizadores);
    private final Usuario ana = Datos.usuario(10L, "ana", "USER", true);

    @BeforeEach
    void preparar() {
        when(actual.exigir("ana")).thenReturn(ana);
        when(actual.exigir("benja")).thenReturn(Datos.usuario(11L, "benja", "USER", true));
        when(actual.exigir("admin")).thenReturn(Datos.usuario(12L, "admin", "ADMIN", true));
        when(juegos.findById(1L)).thenReturn(Optional.of(Datos.evento(1L).getVideojuego()));
        when(categorias.findById(2L)).thenReturn(Optional.of(Datos.evento(1L).getCategoria()));
        when(organizadores.save(any())).thenAnswer(i -> i.getArgument(0));
        when(eventos.save(any())).thenAnswer(i -> Datos.con(i.getArgument(0), "id", 77L));
    }

    private static NuevoEvento evento(Modalidad modalidad, LocalDateTime inicio, LocalDateTime fin, String direccion,
            String enlace, long juego, long categoria) {
        return new NuevoEvento(" Copa ", "Resumen", "Línea 1\r\nLínea 2", juego, categoria, modalidad, inicio, fin,
                "Chile", "Santiago", direccion, enlace, "Requisitos", "Inscripción", 0, 50,
                new Servicios(true, false, true, false, " "), List.of(new Expositor("Kiri", "Final")),
                new NuevoOrganizador("Club", "club@example.com", null));
    }

    private static NuevoEvento presencial() {
        return evento(Modalidad.PRESENCIAL, INICIO, INICIO.plusHours(2), "Calle 1", null, 1, 2);
    }

    @Test
    void publicaConServiciosExpositoresYAutor() {
        assertEquals(77L, service.publicar("ana", presencial()));
        ArgumentCaptor<Evento> c = ArgumentCaptor.forClass(Evento.class);
        verify(eventos).save(c.capture());
        Evento e = c.getValue();
        assertEquals("Copa", e.getNombre());
        assertEquals("Línea 1\nLínea 2", e.getDescripcion());
        assertEquals(new Servicios(true, false, true, false, null), e.getServicios());
        assertEquals(List.of(new Expositor("Kiri", "Final")), e.getExpositores());
        assertEquals(ana, e.getUsuario());
        assertEquals("/eventos/77/portada", e.portada());
        assertEquals("Club", e.getOrganizador().getNombre());
    }

    @Test
    void publicaEventosOnlineConEnlace() {
        assertEquals(77L, service.publicar("ana", evento(Modalidad.ONLINE, INICIO, INICIO, null,
                "https://sala.example", 1, 2)));
    }

    @Test
    void rechazaFechasLugarOReferenciasNoValidas() {
        LocalDateTime ayer = LocalDateTime.now().minusDays(1);
        for (NuevoEvento malo : List.of(
                evento(Modalidad.PRESENCIAL, ayer, INICIO, "Calle", null, 1, 2),
                evento(Modalidad.PRESENCIAL, INICIO, INICIO.minusHours(1), "Calle", null, 1, 2),
                evento(Modalidad.PRESENCIAL, INICIO, INICIO, " ", null, 1, 2),
                evento(Modalidad.ONLINE, INICIO, INICIO, null, null, 1, 2),
                evento(Modalidad.ONLINE, INICIO, INICIO, null, "javascript:alert(1)", 1, 2),
                evento(Modalidad.PRESENCIAL, INICIO, INICIO, "Calle", null, 9, 2),
                evento(Modalidad.PRESENCIAL, INICIO, INICIO, "Calle", null, 1, 9))) {
            assertThrows(SolicitudInvalidaException.class, () -> service.publicar("ana", malo));
        }
        verify(eventos, never()).save(any());
    }

    @Test
    void limitaLosEventosPorDia() {
        when(eventos.countByUsuarioIdAndFechaPublicacionAfter(eq(10L), any()))
                .thenReturn((long) PublicacionService.MAX_EVENTOS_POR_DIA);
        NuevoEvento e = presencial();
        assertThrows(LimiteAlcanzadoException.class, () -> service.publicar("ana", e));
    }

    @Test
    void soloElAutorOUnAdminEliminan() {
        when(eventos.findById(1L)).thenReturn(Optional.of(Datos.con(Datos.evento(1L), "usuario", ana)));
        when(eventos.findById(2L)).thenReturn(Optional.of(Datos.evento(2L)));
        assertThrows(SinPermisoException.class, () -> service.eliminar(1L, "benja"));
        assertThrows(SinPermisoException.class, () -> service.eliminar(2L, "ana"));
        assertThrows(NoEncontradoException.class, () -> service.eliminar(3L, "ana"));
        service.eliminar(1L, "ana");
        service.eliminar(2L, "admin");
        verify(eventos).eliminarPorId(1L);
        verify(eventos).eliminarPorId(2L);
    }

    @Test
    void destacar() {
        Evento e = Datos.evento(1L);
        when(eventos.findById(1L)).thenReturn(Optional.of(e));
        service.destacar(1L, true);
        assertTrue(e.isDestacado());
        assertThrows(NoEncontradoException.class, () -> service.destacar(5L, true));
    }
}
