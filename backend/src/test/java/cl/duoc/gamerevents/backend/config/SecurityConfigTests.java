package cl.duoc.gamerevents.backend.config;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Base64;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;

import cl.duoc.gamerevents.backend.auth.SesionRepository;
import cl.duoc.gamerevents.backend.auth.ValidadorSesion;

class SecurityConfigTests {

    private static final byte[] BYTES = "clave-solo-para-pruebas-unitarias-32b".getBytes();

    private final SecurityConfig config = new SecurityConfig();
    private final SecretKey clave = config.jwtKey(Base64.getEncoder().encodeToString(BYTES));

    private String token(String emisor, Instant vence) {
        JwtClaimsSet datos = JwtClaimsSet.builder().issuer(emisor).subject("jugador1").claim("sid", "sesion-1")
                .issuedAt(vence.minusSeconds(600)).expiresAt(vence).build();
        return config.jwtEncoder(clave).encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), datos)).getTokenValue();
    }

    @Test
    void lasClavesSeCifranConBcryptYSalDistinta() {
        PasswordEncoder encoder = config.passwordEncoder();
        String a = encoder.encode("Gamer#1");
        String b = encoder.encode("Gamer#1");
        assertTrue(a.startsWith("$2a$12$"));
        assertNotEquals(a, b);
        assertTrue(encoder.matches("Gamer#1", a));
        assertFalse(encoder.matches("gamer#1", a));
    }

    @Test
    void laClaveDelJwtDebeTenerAlMenos256Bits() {
        assertArrayEquals(BYTES, clave.getEncoded());
        String corta = Base64.getEncoder().encodeToString("corta".getBytes());
        assertThrows(IllegalStateException.class, () -> config.jwtKey(corta));
    }

    @Test
    void soloSeAceptanTokensVigentesYDelEmisorEsperado() {
        SesionRepository sesiones = mock(SesionRepository.class);
        when(sesiones.contarVigentes(eq("sesion-1"), eq("jugador1"), any())).thenReturn(1L);
        var decoder = config.jwtDecoder(clave, "emisor", new ValidadorSesion(sesiones));
        Instant vigente = Instant.now().plusSeconds(600);
        assertEquals("jugador1", decoder.decode(token("emisor", vigente)).getSubject());
        String otroEmisor = token("otro", vigente);
        String vencido = token("emisor", Instant.now().minusSeconds(3600));
        assertThrows(JwtException.class, () -> decoder.decode(otroEmisor));
        assertThrows(JwtException.class, () -> decoder.decode(vencido));
        // El mismo token deja de aceptarse cuando se cierra la sesión.
        when(sesiones.contarVigentes(any(), any(), any())).thenReturn(0L);
        String cerrado = token("emisor", vigente);
        assertThrows(JwtException.class, () -> decoder.decode(cerrado));
    }
}
