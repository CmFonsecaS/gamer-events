package cl.duoc.gamerevents.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import cl.duoc.gamerevents.backend.auth.AuthDtos.LoginRequest;
import cl.duoc.gamerevents.backend.auth.AuthDtos.LoginResponse;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

class AuthDtosTests {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void laContrasenaNuncaApareceAlImprimirLaSolicitud() {
        String texto = new LoginRequest("jugador1", "Secreta#1").toString();
        assertTrue(texto.contains("jugador1"));
        assertFalse(texto.contains("Secreta#1"));
    }

    @Test
    void validaCamposObligatoriosYLargos() {
        assertTrue(validador.validate(new LoginRequest("jugador1", "clave")).isEmpty());
        assertEquals(2, validador.validate(new LoginRequest(" ", null)).size());
        assertEquals(2, validador.validate(new LoginRequest("u".repeat(121), "p".repeat(101))).size());
    }

    @Test
    void laRespuestaConservaLosDatosDeLaSesion() {
        LoginResponse r = new LoginResponse("t", "Bearer", 1800, "jugador1", "Jugador", "USER", "r");
        assertEquals("t", r.token());
        assertEquals("Bearer", r.tipo());
        assertEquals(1800, r.expiraEnSegundos());
        assertEquals("Jugador", r.nombre());
        assertEquals("USER", r.rol());
    }
}
