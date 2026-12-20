package cl.duoc.gamerevents.backend.perfil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import cl.duoc.gamerevents.backend.Datos;
import cl.duoc.gamerevents.backend.auth.AuthDtos.LoginResponse;
import cl.duoc.gamerevents.backend.auth.SesionService;
import cl.duoc.gamerevents.backend.auth.Usuario;
import cl.duoc.gamerevents.backend.auth.UsuarioActual;
import cl.duoc.gamerevents.backend.auth.UsuarioRepository;
import cl.duoc.gamerevents.backend.comunidad.Comentario;
import cl.duoc.gamerevents.backend.comunidad.ComentarioRepository;
import cl.duoc.gamerevents.backend.comunidad.SolicitudInvalidaException;
import cl.duoc.gamerevents.backend.empresa.EmpresaDtos;
import cl.duoc.gamerevents.backend.empresa.PublicidadRepository;
import cl.duoc.gamerevents.backend.empresa.Seccion;
import cl.duoc.gamerevents.backend.evento.EventoRepository;
import cl.duoc.gamerevents.backend.evento.VideojuegoRepository;
import cl.duoc.gamerevents.backend.perfil.PerfilDtos.CambiosPerfil;
import cl.duoc.gamerevents.backend.perfil.PerfilDtos.PerfilDto;

class PerfilServiceTests {

    private final UsuarioActual actual = mock(UsuarioActual.class);
    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final PerfilRepository perfiles = mock(PerfilRepository.class);
    private final VideojuegoRepository videojuegos = mock(VideojuegoRepository.class);
    private final EventoRepository eventos = mock(EventoRepository.class);
    private final ComentarioRepository comentarios = mock(ComentarioRepository.class);
    private final PublicidadRepository publicidad = mock(PublicidadRepository.class);
    private final SesionService sesiones = mock(SesionService.class);
    private final PerfilService service = new PerfilService(actual, usuarios, perfiles, videojuegos, eventos,
            comentarios, publicidad, sesiones);

    private final Usuario ana = Datos.usuario(10L, "ana", "USER", true);
    private final Perfil perfil = new Perfil(10L);

    @BeforeEach
    void preparar() {
        when(actual.exigir("ana")).thenReturn(ana);
        when(perfiles.findById(10L)).thenReturn(Optional.of(perfil));
        when(videojuegos.findAllById(Set.of(1L))).thenReturn(List.of(Datos.evento(1L).getVideojuego()));
        when(videojuegos.findAllById(Set.of())).thenReturn(List.of());
    }

    private static CambiosPerfil cambios(String username, String nombre, String avatar, List<Long> juegos,
            boolean avisos) {
        return new CambiosPerfil(username, nombre, avatar, juegos, avisos, avisos, avisos);
    }

    @Test
    void sinCambiosDeIdentificacionSeConservaLaSesion() {
        assertNull(service.actualizar("ana", cambios("ana", "Nombre de ana", "robot", List.of(1L, 1L), true)).sesion());
        assertEquals("robot", perfil.getAvatar());
        assertEquals(1, perfil.getJuegos().size());
        assertTrue(perfil.isAvisarPromociones());
        verify(perfiles).save(perfil);
        verify(sesiones, never()).reiniciar(any());
    }

    @Test
    void cambiarElUsuarioOElNombreEntregaTokensNuevos() {
        LoginResponse nueva = new LoginResponse("jwt", "Bearer", 900, "ana2", "Ana", "USER", "s.1");
        when(sesiones.reiniciar(ana)).thenReturn(nueva);
        // El mismo usuario con otra combinación de mayúsculas no cuenta como ocupado.
        when(usuarios.findByUsername("Ana")).thenReturn(Optional.of(ana));
        assertSame(nueva, service.actualizar("ana", cambios("Ana", "Ana", "robot", List.of(), false)).sesion());
        assertEquals("Ana", ana.getUsername());
        assertSame(nueva, service.actualizar("ana", cambios("Ana", "Otra", "robot", List.of(), false)).sesion());
    }

    @Test
    void rechazaDatosNoValidos() {
        when(usuarios.findByUsername("benja")).thenReturn(Optional.of(Datos.usuario(11L, "benja", "USER", true)));
        for (CambiosPerfil malo : List.of(
                cambios("ana", "Ana", "../../etc", List.of(), false),
                cambios("ana", "Ana", "robot", List.of(99L), false),
                cambios("benja", "Ana", "robot", List.of(), false))) {
            assertThrows(SolicitudInvalidaException.class, () -> service.actualizar("ana", malo));
        }
        assertEquals("ana", ana.getUsername());
    }

    @Test
    void losAvisosRespetanLasOpcionesElegidas() {
        var evento = Datos.evento(1L);
        when(eventos.findByVideojuegoIdInAndFechaFinAfterOrderByFechaInicioAsc(eq(List.of(1L)), any(), any()))
                .thenReturn(List.of(evento));
        when(comentarios.findEnEventosDe(eq(10L), any()))
                .thenReturn(List.of(new Comentario(evento, Datos.usuario(11L, "benja", "USER", true), "Hola")));
        when(publicidad.findActivasDe(eq(Seccion.INICIO), any()))
                .thenReturn(List.of(new EmpresaDtos.Aviso("Oferta", "20%", "/img/a.svg", "Tienda", null)));
        perfil.cambiarJuegos(List.of(evento.getVideojuego()));
        perfil.cambiarAvisos(true, true, true);
        PerfilDto p = service.ver("ana");
        assertEquals(List.of("EVENTO", "COMENTARIO", "PROMOCION"), p.avisos().stream().map(a -> a.tipo()).toList());
        assertEquals(List.of(1L), p.juegos());
        assertEquals("ana@example.com", p.email());
        perfil.cambiarAvisos(false, false, false);
        assertTrue(service.ver("ana").avisos().isEmpty());
        perfil.cambiarAvisos(true, false, false);
        perfil.cambiarJuegos(List.of());
        assertTrue(service.ver("ana").avisos().isEmpty());
    }

    @Test
    void unaCuentaSinPerfilUsaElInicial() {
        when(perfiles.findById(10L)).thenReturn(Optional.empty());
        assertEquals("mando", service.ver("ana").avatar());
    }
}
