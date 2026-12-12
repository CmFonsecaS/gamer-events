package cl.duoc.gamerevents.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import cl.duoc.gamerevents.backend.Datos;
import cl.duoc.gamerevents.backend.auth.AuthDtos.LoginRequest;
import cl.duoc.gamerevents.backend.auth.AuthDtos.LoginResponse;

class AuthControllerTests {

    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final JwtService jwt = mock(JwtService.class);
    private AuthController controller;

    @BeforeEach
    void preparar() {
        controller = new AuthController(usuarios, encoder, jwt, new LoginAttemptService());
        registrar("jugador1", "USER", true);
        registrar("moderador", "ADMIN", true);
        registrar("inactivo", "USER", false);
        when(encoder.matches(eq("correcta"), startsWith("hash-"))).thenReturn(true);
        when(jwt.emitir(any())).thenReturn("token-firmado");
        when(jwt.duracionSegundos()).thenReturn(1800L);
    }

    private void registrar(String username, String rol, boolean activo) {
        when(usuarios.findByUsername(username))
                .thenReturn(Optional.of(Datos.usuario(1L, username, rol, activo)));
    }

    private static String detalle(ResponseEntity<?> r) {
        return ((ProblemDetail) r.getBody()).getDetail();
    }

    @ParameterizedTest
    @CsvSource({"jugador1,USER", "moderador,ADMIN", "'  jugador1  ',USER"})
    void loginJsonEntregaTokenNombreYRol(String username, String rol) {
        ResponseEntity<?> r = controller.login(new LoginRequest(username, "correcta"));
        assertEquals(HttpStatus.OK, r.getStatusCode());
        assertEquals(new LoginResponse("token-firmado", "Bearer", 1800, "Nombre de " + username.trim(), rol),
                r.getBody());
    }

    /** Usuario inexistente, clave errónea y cuenta inactiva reciben exactamente la misma respuesta. */
    @ParameterizedTest
    @CsvSource({"noexiste,correcta", "jugador1,incorrecta", "inactivo,correcta"})
    void todosLosRechazosRespondenIgual(String username, String password) {
        ResponseEntity<?> r = controller.login(new LoginRequest(username, password));
        assertEquals(HttpStatus.UNAUTHORIZED, r.getStatusCode());
        assertEquals("Usuario o contraseña incorrectos.", detalle(r));
        verify(jwt, never()).emitir(any());
    }

    @Test
    void usuarioInexistenteTambienComparaUnHashParaNoRevelarlePorTiempo() {
        controller.login(new LoginRequest("noexiste", "x"));
        verify(encoder).matches(eq("x"), startsWith("$2a$12$"));
    }

    @Test
    void alQuintoFalloSeBloqueaAunqueLaClaveSeaCorrecta() {
        for (int i = 0; i < 5; i++) {
            controller.login(new LoginRequest("jugador1", "incorrecta"));
        }
        ResponseEntity<?> r = controller.login(new LoginRequest("jugador1", "correcta"));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, r.getStatusCode());
        // El bloqueo es por usuario: no perjudica a los demás.
        assertEquals(HttpStatus.OK, controller.login(new LoginRequest("moderador", "correcta")).getStatusCode());
    }

    @Test
    void loginPorFormularioEntregaElTokenComoTexto() {
        ResponseEntity<?> r = controller.loginFormulario("jugador1", "correcta");
        assertEquals(HttpStatus.OK, r.getStatusCode());
        assertEquals(MediaType.TEXT_PLAIN, r.getHeaders().getContentType());
        assertEquals("token-firmado", r.getBody());
    }

    @Test
    void loginPorFormularioRechazaClaveIncorrecta() {
        assertEquals(HttpStatus.UNAUTHORIZED, controller.loginFormulario("jugador1", "mala").getStatusCode());
    }

    static Object[][] formulariosInvalidos() {
        return new Object[][] {{" ", "x"}, {"jugador1", " "}, {"u".repeat(51), "x"}, {"jugador1", "p".repeat(101)}};
    }

    @ParameterizedTest
    @MethodSource("formulariosInvalidos")
    void formularioInvalidoNoConsultaLaBase(String user, String pass) {
        assertEquals(HttpStatus.BAD_REQUEST, controller.loginFormulario(user, pass).getStatusCode());
        verify(usuarios, never()).findByUsername(anyString());
    }
}
