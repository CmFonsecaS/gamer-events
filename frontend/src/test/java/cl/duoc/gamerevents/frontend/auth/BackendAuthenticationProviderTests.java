package cl.duoc.gamerevents.frontend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import cl.duoc.gamerevents.frontend.api.ApiModels.LoginResponse;
import cl.duoc.gamerevents.frontend.api.BackendClient;
import cl.duoc.gamerevents.frontend.api.BackendNoDisponibleException;

class BackendAuthenticationProviderTests {

    private final BackendClient backend = mock(BackendClient.class);
    private final BackendAuthenticationProvider provider = new BackendAuthenticationProvider(backend);

    private static Authentication credenciales(Object username, Object password) {
        return UsernamePasswordAuthenticationToken.unauthenticated(username, password);
    }

    private void backendResponde(LoginResponse r) {
        when(backend.login("ana", "clave")).thenReturn(r);
    }

    @ParameterizedTest
    @ValueSource(strings = {"USER", "EMPRESA", "ADMIN"})
    void creaLaSesionConElRolQueEntregaElBackend(String rol) {
        backendResponde(new LoginResponse("jwt", "Bearer", 1800, "ana", "Ana", rol, "r"));
        Authentication r = provider.authenticate(credenciales(" ana ", "clave"));
        UsuarioSesion u = (UsuarioSesion) r.getPrincipal();
        assertTrue(r.isAuthenticated());
        assertEquals("ROLE_" + rol, r.getAuthorities().iterator().next().getAuthority());
        assertEquals("ana", u.username());
        assertEquals("jwt", u.token());
        assertFalse(u.tokenVencido());
        // La contraseña no se conserva en la sesión.
        assertNull(r.getCredentials());
    }

    static Object[][] credencialesInvalidas() {
        return new Object[][] {{"", "x"}, {"ana", ""}, {"ana", null}, {"u".repeat(121), "x"}, {"ana", "p".repeat(101)}};
    }

    @ParameterizedTest
    @MethodSource("credencialesInvalidas")
    void noConsultaAlBackendConCredencialesInvalidas(String username, String password) {
        Authentication c = credenciales(username, password);
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(c));
        verifyNoInteractions(backend);
    }

    @Test
    void unNombreNuloSeRechaza() {
        Authentication c = mock(Authentication.class);
        assertThrows(BadCredentialsException.class, () -> provider.authenticate(c));
    }

    /** Nunca se asigna un rol por defecto: si la respuesta no es clara, no hay sesión. */
    @Test
    void rechazaRespuestasIncompletasOConRolDesconocido() {
        Authentication c = credenciales("ana", "clave");
        LoginResponse[] respuestas = {null, new LoginResponse(null, "Bearer", 1800, "ana", "Ana", "USER", "r"),
                new LoginResponse("jwt", "Bearer", 1800, "ana", "Ana", "SUPERUSUARIO", "r")};
        for (LoginResponse r : respuestas) {
            backendResponde(r);
            assertThrows(AuthenticationServiceException.class, () -> provider.authenticate(c));
        }
    }

    @Test
    void backendApagado() {
        when(backend.login("ana", "clave")).thenThrow(new BackendNoDisponibleException("x", null));
        Authentication c = credenciales("ana", "clave");
        assertThrows(AuthenticationServiceException.class, () -> provider.authenticate(c));
    }

    @Test
    void soloAtiendeUsuarioYContrasena() {
        assertTrue(provider.supports(UsernamePasswordAuthenticationToken.class));
        assertFalse(provider.supports(Authentication.class));
    }
}
