package cl.duoc.gamerevents.frontend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import cl.duoc.gamerevents.frontend.api.AccionRechazadaException;
import cl.duoc.gamerevents.frontend.api.BackendNoDisponibleException;

class ErroresWebTests {

    private final ErroresWeb errores = new ErroresWeb();

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void alExpirarSeCierraLaSesion() {
        MockHttpSession session = new MockHttpSession();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSession(session);
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("ana", null));
        assertEquals("redirect:/login?expirada", errores.sesionExpirada(request));
        assertTrue(session.isInvalid());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void alExpirarSinSesionTambienVaAlLogin() {
        assertEquals("redirect:/login?expirada", errores.sesionExpirada(new MockHttpServletRequest()));
    }

    @Test
    void backendCaidoNoMuestraDetallesTecnicos() {
        var mv = errores.backendCaido(new BackendNoDisponibleException("http://interno:8091", null));
        assertEquals("error", mv.getViewName());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, mv.getStatus());
        assertEquals(503, mv.getModel().get("status"));
        assertFalse(mv.getModel().get("mensaje").toString().contains("interno"));
    }

    @Test
    void rechazosYArchivosMuyGrandes() {
        assertEquals("Motivo", errores.accionRechazada(new AccionRechazadaException("Motivo")).getModel().get("mensaje"));
        assertEquals(HttpStatus.CONTENT_TOO_LARGE, errores.archivosMuyGrandes().getStatus());
    }

    @Test
    void direccionInvalida() {
        assertEquals(HttpStatus.BAD_REQUEST, errores.solicitudInvalida().getStatus());
    }
}
