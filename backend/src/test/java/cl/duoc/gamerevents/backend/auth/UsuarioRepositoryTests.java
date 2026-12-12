package cl.duoc.gamerevents.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

import cl.duoc.gamerevents.backend.RepositorioTest;

@RepositorioTest
class UsuarioRepositoryTests {

    @Autowired
    UsuarioRepository usuarios;

    @ParameterizedTest
    @CsvSource({"jugador1,USER", "jugador2,USER", "jugador3,USER", "moderador,ADMIN"})
    void encuentraLosUsuariosYSusClavesEstanCifradas(String username, String rol) {
        Usuario u = usuarios.findByUsername(username).orElseThrow();
        assertEquals(rol, u.getRol());
        assertTrue(u.getPasswordHash().startsWith("$2"), "la clave debe guardarse con BCrypt");
    }

    @Test
    void usuarioInexistenteOInyeccionNoDevuelveNada() {
        assertTrue(usuarios.findByUsername("noexiste").isEmpty());
        assertTrue(usuarios.findByUsername("' OR '1'='1").isEmpty());
    }
}
