package cl.duoc.gamerevents.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import cl.duoc.gamerevents.backend.auth.AuthDtos.LoginResponse;
import cl.duoc.gamerevents.backend.auth.AuthDtos.TokenRenovacion;

class SesionControllerTests {

    private final SesionService service = mock(SesionService.class);
    private final SesionController controller = new SesionController(service);

    @Test
    void renovarEntregaTokensNuevosO401() {
        LoginResponse r = new LoginResponse("jwt", "Bearer", 900, "ana", "Ana", "USER", "s.2");
        when(service.renovar("s.1")).thenReturn(Optional.of(r));
        when(service.renovar("malo")).thenReturn(Optional.empty());
        assertEquals(r, controller.renovar(new TokenRenovacion("s.1")).getBody());
        assertEquals(HttpStatus.UNAUTHORIZED, controller.renovar(new TokenRenovacion("malo")).getStatusCode());
    }

    @Test
    void cerrar() {
        controller.cerrar(new TokenRenovacion("s.1"));
        verify(service).cerrar("s.1");
    }

    @Test
    void losTokensNoAparecenAlImprimir() {
        assertFalse(new TokenRenovacion("secreto").toString().contains("secreto"));
        assertFalse(new LoginResponse("jwt-x", "Bearer", 1, "ana", "Ana", "USER", "ref-x").toString().contains("-x"));
    }
}
