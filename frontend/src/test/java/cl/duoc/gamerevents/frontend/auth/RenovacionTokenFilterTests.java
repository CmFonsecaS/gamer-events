package cl.duoc.gamerevents.frontend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import cl.duoc.gamerevents.frontend.api.ApiModels.LoginResponse;
import cl.duoc.gamerevents.frontend.api.BackendClient;
import cl.duoc.gamerevents.frontend.api.BackendNoDisponibleException;

class RenovacionTokenFilterTests {

    private static final String CLAVE = HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY;

    private final BackendClient backend = mock(BackendClient.class);
    private final SessionRegistryImpl registro = new SessionRegistryImpl();
    private final RenovacionTokenFilter filtro = new RenovacionTokenFilter(backend, new GestorSesion(registro));
    private final MockHttpSession sesion = new MockHttpSession();

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private static SecurityContext contexto(String token, int segundos) {
        return new SecurityContextImpl(GestorSesion.autenticacion(
                new UsuarioSesion("ana", "Ana", "USER", token, Instant.now().plusSeconds(segundos), "s.1")));
    }

    private String tokenTrasFiltrar(SecurityContext actual, SecurityContext guardado) throws Exception {
        SecurityContextHolder.setContext(actual);
        sesion.setAttribute(CLAVE, guardado);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(sesion);
        MockFilterChain cadena = new MockFilterChain();
        filtro.doFilter(request, new MockHttpServletResponse(), cadena);
        assertNotNull(cadena.getRequest());
        return ((UsuarioSesion) SecurityContextHolder.getContext().getAuthentication().getPrincipal()).token();
    }

    @Test
    void renuevaElTokenPorVencerYLoGuardaEnLaSesion() throws Exception {
        when(backend.renovar("s.1")).thenReturn(Optional.of(
                new LoginResponse("nuevo", "Bearer", 900, "ana", "Ana", "USER", "s.2")));
        SecurityContext c = contexto("viejo", 30);
        assertEquals("nuevo", tokenTrasFiltrar(c, c));
        UsuarioSesion guardado = (UsuarioSesion) ((SecurityContext) sesion.getAttribute(CLAVE))
                .getAuthentication().getPrincipal();
        assertEquals("s.2", guardado.refreshToken());
        assertEquals(1, registro.getAllSessions(guardado, false).size());
    }

    @Test
    void noRenuevaUnTokenVigente() throws Exception {
        SecurityContext c = contexto("vigente", 600);
        assertEquals("vigente", tokenTrasFiltrar(c, c));
        verify(backend, never()).renovar(anyString());
    }

    /** El token de renovación sirve una vez: si otra petición ya lo usó, se aprovecha su resultado. */
    @Test
    void siOtraPeticionYaRenovoUsaEseToken() throws Exception {
        assertEquals("ya-renovado", tokenTrasFiltrar(contexto("viejo", 30), contexto("ya-renovado", 600)));
        verify(backend, never()).renovar(anyString());
    }

    @Test
    void siNoSePuedeRenovarLaPeticionContinua() throws Exception {
        SecurityContext c = contexto("viejo", 30);
        when(backend.renovar("s.1")).thenReturn(Optional.empty());
        assertEquals("viejo", tokenTrasFiltrar(c, c));
        when(backend.renovar("s.1")).thenThrow(new BackendNoDisponibleException("x", null));
        assertEquals("viejo", tokenTrasFiltrar(c, c));
        assertEquals("viejo", tokenTrasFiltrar(c, null));
    }

    @Test
    void ignoraPeticionesSinSesionOSinUsuarioDelSitio() throws Exception {
        MockFilterChain cadena = new MockFilterChain();
        filtro.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), cadena);
        assertNotNull(cadena.getRequest());
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(sesion);
        filtro.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("x", null));
        MockHttpServletRequest otra = new MockHttpServletRequest();
        otra.setSession(sesion);
        filtro.doFilter(otra, new MockHttpServletResponse(), new MockFilterChain());
        verify(backend, never()).renovar(anyString());
    }
}
