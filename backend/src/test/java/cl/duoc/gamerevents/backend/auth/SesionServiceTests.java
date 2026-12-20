package cl.duoc.gamerevents.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import cl.duoc.gamerevents.backend.Datos;
import cl.duoc.gamerevents.backend.auth.AuthDtos.LoginResponse;

class SesionServiceTests {

    private final SesionRepository repo = mock(SesionRepository.class);
    private final JwtService jwt = mock(JwtService.class);
    private final SesionService service = new SesionService(repo, jwt, 8);
    private final Usuario ana = Datos.usuario(1L, "ana", "USER", true);
    private Sesion guardada;

    @BeforeEach
    void preparar() {
        when(jwt.emitir(any(), any())).thenReturn("jwt");
        when(jwt.duracionSegundos()).thenReturn(900L);
        when(repo.save(any())).thenAnswer(i -> guardada = i.getArgument(0));
        when(repo.findParaActualizar(any())).thenAnswer(i ->
                Optional.ofNullable(guardada).filter(s -> s.getId().equals(i.getArgument(0))));
    }

    @Test
    void abrirEntregaLosTokensYSoloGuardaElHash() {
        LoginResponse r = service.abrir(ana);
        assertEquals("jwt", r.token());
        assertEquals("ana", r.username());
        assertTrue(r.refreshToken().startsWith(guardada.getId() + "."));
        String secreto = r.refreshToken().substring(37);
        assertEquals(SesionService.hash(secreto), guardada.getRefreshHash());
        assertNotEquals(secreto, guardada.getRefreshHash());
        assertEquals(guardada.getCreada().plusHours(8), guardada.getExpira());
        verify(repo).eliminarVencidas(eq(1L), any());
    }

    @Test
    void renovarCambiaElTokenDeRenovacion() {
        String primero = service.abrir(ana).refreshToken();
        String segundo = service.renovar(primero).orElseThrow().refreshToken();
        assertNotEquals(primero, segundo);
        assertTrue(service.renovar(segundo).isPresent());
    }

    /** Un token copiado y usado dos veces cierra la sesión: tampoco sirve ya el token legítimo. */
    @Test
    void reutilizarUnTokenRevocaLaSesionCompleta() {
        String primero = service.abrir(ana).refreshToken();
        String vigente = service.renovar(primero).orElseThrow().refreshToken();
        assertTrue(service.renovar(primero).isEmpty());
        assertTrue(guardada.isRevocada());
        assertTrue(service.renovar(vigente).isEmpty());
    }

    @Test
    void noSeRenuevaUnaSesionVencidaInexistenteODeUnaCuentaInactiva() {
        String token = service.abrir(ana).refreshToken();
        assertTrue(service.renovar("sin-separador").isEmpty());
        assertTrue(service.renovar("otra.x").isEmpty());
        Datos.con(ana, "activo", false);
        assertTrue(service.renovar(token).isEmpty());
        Datos.con(ana, "activo", true);
        Datos.con(guardada, "expira", LocalDateTime.now().minusMinutes(1));
        assertTrue(service.renovar(token).isEmpty());
    }

    @Test
    void cerrarExigeElTokenVigente() {
        String token = service.abrir(ana).refreshToken();
        service.cerrar(guardada.getId() + ".otro");
        assertFalse(guardada.isRevocada());
        service.cerrar(token);
        assertTrue(guardada.isRevocada());
    }

    @Test
    void reiniciarCierraLasDemasSesiones() {
        assertEquals("ana", service.reiniciar(ana).username());
        verify(repo).revocarTodas(1L);
    }
}
