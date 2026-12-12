package cl.duoc.gamerevents.backend.auth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LoginAttemptServiceTests {

    private static final Instant AHORA = Instant.parse("2026-12-01T12:00:00Z");

    private final Clock reloj = mock(Clock.class);
    private final LoginAttemptService service = new LoginAttemptService(reloj);

    @BeforeEach
    void preparar() {
        when(reloj.instant()).thenReturn(AHORA);
    }

    private void fallar(String username, int veces) {
        for (int i = 0; i < veces; i++) {
            service.registrarFallo(username);
        }
    }

    @Test
    void seBloqueaSoloAlLlegarAlMaximo() {
        assertFalse(service.estaBloqueado("ana"));
        fallar("ana", LoginAttemptService.MAX_INTENTOS - 1);
        assertFalse(service.estaBloqueado("ana"));
        fallar("ana", 1);
        assertTrue(service.estaBloqueado("ana"));
    }

    @Test
    void elBloqueoTerminaYElConteoParteDeNuevo() {
        fallar("ana", LoginAttemptService.MAX_INTENTOS);
        when(reloj.instant()).thenReturn(AHORA.plus(LoginAttemptService.BLOQUEO));
        assertFalse(service.estaBloqueado("ana"));
        fallar("ana", 1);
        assertFalse(service.estaBloqueado("ana"));
    }

    @Test
    void unFalloDuranteElBloqueoNoLoLevanta() {
        fallar("ana", LoginAttemptService.MAX_INTENTOS + 1);
        assertTrue(service.estaBloqueado("ana"));
    }

    @Test
    void unLoginCorrectoReiniciaElConteo() {
        fallar("ana", LoginAttemptService.MAX_INTENTOS - 1);
        service.registrarExito("ana");
        fallar("ana", 1);
        assertFalse(service.estaBloqueado("ana"));
    }

    @Test
    void mayusculasYEspaciosNoEvadenElBloqueoNiAfectanAOtros() {
        fallar("Ana", LoginAttemptService.MAX_INTENTOS);
        assertTrue(service.estaBloqueado("  ANA "));
        assertFalse(service.estaBloqueado("benja"));
    }

    @Test
    void aceptaUnNombreNulo() {
        fallar(null, LoginAttemptService.MAX_INTENTOS);
        assertTrue(service.estaBloqueado(null));
        assertTrue(service.estaBloqueado(""));
    }
}
