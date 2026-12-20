package cl.duoc.gamerevents.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import cl.duoc.gamerevents.backend.Datos;

class JwtServiceTests {

    private static final SecretKey CLAVE =
            new SecretKeySpec("clave-solo-para-pruebas-unitarias-32b".getBytes(), "HmacSHA256");

    private final JwtService service =
            new JwtService(NimbusJwtEncoder.withSecretKey(CLAVE).build(), "emisor-prueba", 30);

    private Jwt emitirYLeer(String username, String rol) {
        return NimbusJwtDecoder.withSecretKey(CLAVE).build()
                .decode(service.emitir(Datos.usuario(1L, username, rol, true), "sesion-1"));
    }

    @Test
    void elTokenIdentificaAlUsuarioYVenceEnElPlazoConfigurado() {
        Jwt jwt = emitirYLeer("jugador1", "USER");
        assertEquals("jugador1", jwt.getSubject());
        assertEquals("emisor-prueba", jwt.getClaimAsString("iss"));
        assertEquals(List.of("USER"), jwt.getClaimAsStringList("roles"));
        assertEquals("eventos.leer comunidad.escribir perfil.editar eventos.publicar", jwt.getClaimAsString("scope"));
        assertEquals("sesion-1", jwt.getClaimAsString("sid"));
        assertEquals(Duration.ofMinutes(30), Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()));
        assertEquals(1800, service.duracionSegundos());
    }

    @Test
    void cadaRolSumaSoloSusPermisos() {
        assertTrue(emitirYLeer("moderador", "ADMIN").getClaimAsString("scope").endsWith(" eventos.moderar"));
        assertTrue(emitirYLeer("empresa1", "EMPRESA").getClaimAsString("scope").endsWith(" publicidad.gestionar"));
    }

    /** El token solo lleva lo necesario: ni contraseña ni datos personales. */
    @Test
    void elTokenNoIncluyeDatosPersonales() {
        Jwt jwt = emitirYLeer("jugador1", "USER");
        assertEquals(Set.of("iss", "sub", "jti", "iat", "exp", "scope", "roles", "sid"), jwt.getClaims().keySet());
        assertNull(jwt.getClaim("nombre"));
    }

    @Test
    void cadaTokenTieneUnIdentificadorDistinto() {
        assertNotEquals(emitirYLeer("jugador1", "USER").getId(), emitirYLeer("jugador1", "USER").getId());
    }
}
