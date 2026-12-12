package cl.duoc.gamerevents.backend.config;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

class SecurityConfigTests {

    private static final byte[] BYTES = "clave-solo-para-pruebas-unitarias-32b".getBytes();

    private final SecurityConfig config = new SecurityConfig();
    private final SecretKey clave = config.jwtKey(Base64.getEncoder().encodeToString(BYTES));

    private String token(String emisor, Instant vence) {
        JwtClaimsSet datos = JwtClaimsSet.builder().issuer(emisor).subject("jugador1")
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
        var decoder = config.jwtDecoder(clave, "emisor");
        Instant vigente = Instant.now().plusSeconds(600);
        assertEquals("jugador1", decoder.decode(token("emisor", vigente)).getSubject());
        String otroEmisor = token("otro", vigente);
        String vencido = token("emisor", Instant.now().minusSeconds(3600));
        assertThrows(JwtException.class, () -> decoder.decode(otroEmisor));
        assertThrows(JwtException.class, () -> decoder.decode(vencido));
    }
}
