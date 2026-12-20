package cl.duoc.gamerevents.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import cl.duoc.gamerevents.backend.Datos;

class UsuarioTests {

    @Test
    void entregaSusDatos() {
        Usuario u = Datos.usuario(7L, "jugador1", "USER", true);
        assertEquals(7L, u.getId());
        assertEquals("jugador1", u.getUsername());
        assertEquals("hash-jugador1", u.getPasswordHash());
        assertEquals("Nombre de jugador1", u.getNombre());
        assertEquals("USER", u.getRol());
        assertTrue(u.isActivo());
    }

    @Test
    void unaCuentaRegistradaQuedaActivaYPuedeCambiarSuIdentificacion() {
        Usuario u = new Usuario("ana", "hash", "Ana", "ana@example.com", Usuario.ROL_USER);
        assertTrue(u.isActivo());
        assertEquals("ana@example.com", u.getEmail());
        assertNotNull(u.getFechaRegistro());
        u.cambiarIdentificacion("ana2", "Ana Dos");
        assertEquals("ana2", u.getUsername());
        assertEquals("Ana Dos", u.getNombre());
    }

    @Test
    void unUsuarioNuevoNoEstaActivoPorDefecto() {
        assertFalse(new Usuario().isActivo());
    }
}
