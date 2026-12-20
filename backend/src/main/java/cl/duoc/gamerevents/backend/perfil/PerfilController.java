package cl.duoc.gamerevents.backend.perfil;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.gamerevents.backend.perfil.PerfilDtos.CambiosPerfil;
import cl.duoc.gamerevents.backend.perfil.PerfilDtos.PerfilActualizado;
import cl.duoc.gamerevents.backend.perfil.PerfilDtos.PerfilDto;
import jakarta.validation.Valid;

/** Perfil propio: la cuenta es siempre la del JWT, nunca un identificador enviado por el cliente. */
@RestController
@RequestMapping("/api/perfil")
public class PerfilController {

    private final PerfilService service;

    public PerfilController(PerfilService service) {
        this.service = service;
    }

    @GetMapping
    public PerfilDto ver(@AuthenticationPrincipal Jwt jwt) {
        return service.ver(jwt.getSubject());
    }

    @PutMapping
    public PerfilActualizado actualizar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CambiosPerfil cambios) {
        return service.actualizar(jwt.getSubject(), cambios);
    }
}
