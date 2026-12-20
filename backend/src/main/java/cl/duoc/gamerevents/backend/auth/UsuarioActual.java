package cl.duoc.gamerevents.backend.auth;

import org.springframework.stereotype.Component;

import cl.duoc.gamerevents.backend.comunidad.SinPermisoException;

/** Obtiene la cuenta activa que corresponde al "sub" del JWT. */
@Component
public class UsuarioActual {

    private final UsuarioRepository usuarios;

    public UsuarioActual(UsuarioRepository usuarios) {
        this.usuarios = usuarios;
    }

    public Usuario exigir(String username) {
        return usuarios.findByUsername(username).filter(Usuario::isActivo).orElseThrow(SinPermisoException::new);
    }
}
