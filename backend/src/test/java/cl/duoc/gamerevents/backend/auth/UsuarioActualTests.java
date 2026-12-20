package cl.duoc.gamerevents.backend.auth;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import cl.duoc.gamerevents.backend.Datos;
import cl.duoc.gamerevents.backend.comunidad.SinPermisoException;

class UsuarioActualTests {

    @Test
    void soloAceptaCuentasActivas() {
        UsuarioRepository usuarios = mock(UsuarioRepository.class);
        UsuarioActual actual = new UsuarioActual(usuarios);
        Usuario ana = Datos.usuario(1L, "ana", "USER", true);
        when(usuarios.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(usuarios.findByUsername("inactiva")).thenReturn(Optional.of(Datos.usuario(2L, "inactiva", "USER", false)));
        assertSame(ana, actual.exigir("ana"));
        assertThrows(SinPermisoException.class, () -> actual.exigir("inactiva"));
        assertThrows(SinPermisoException.class, () -> actual.exigir("nadie"));
    }
}
