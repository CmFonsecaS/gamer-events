package cl.duoc.gamerevents.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class ValidadorSesionTests {

    private final SesionRepository sesiones = mock(SesionRepository.class);
    private final ValidadorSesion validador = new ValidadorSesion(sesiones);

    private boolean rechaza(String sid) {
        Jwt.Builder b = Jwt.withTokenValue("t").header("alg", "HS256").subject("ana");
        if (sid != null) {
            b.claim("sid", sid);
        }
        return validador.validate(b.build()).hasErrors();
    }

    @Test
    void exigeUnaSesionAbierta() {
        when(sesiones.contarVigentes(eq("abierta"), eq("ana"), any())).thenReturn(1L);
        assertEquals(false, rechaza("abierta"));
        assertEquals(true, rechaza("cerrada"));
        assertEquals(true, rechaza(null));
    }
}
