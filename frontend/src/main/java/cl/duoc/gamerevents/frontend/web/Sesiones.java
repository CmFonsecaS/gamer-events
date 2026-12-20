package cl.duoc.gamerevents.frontend.web;

import cl.duoc.gamerevents.frontend.api.SesionExpiradaException;
import cl.duoc.gamerevents.frontend.auth.UsuarioSesion;

/** Obtiene el JWT de la sesión; si falta o venció, obliga a iniciar sesión de nuevo. */
final class Sesiones {

    private Sesiones() {
    }

    static String token(UsuarioSesion usuario) {
        if (usuario == null || usuario.tokenVencido()) {
            throw new SesionExpiradaException();
        }
        return usuario.token();
    }
}
