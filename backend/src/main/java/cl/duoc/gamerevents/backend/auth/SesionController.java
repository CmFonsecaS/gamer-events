package cl.duoc.gamerevents.backend.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.gamerevents.backend.auth.AuthDtos.TokenRenovacion;
import jakarta.validation.Valid;

/** Renovación y cierre de sesión. La credencial es el propio token de renovación. */
@RestController
@RequestMapping("/api/sesion")
public class SesionController {

    private final SesionService sesiones;

    public SesionController(SesionService sesiones) {
        this.sesiones = sesiones;
    }

    @PostMapping("/renovar")
    public ResponseEntity<Object> renovar(@Valid @RequestBody TokenRenovacion solicitud) {
        return sesiones.renovar(solicitud.refreshToken())
                .map(r -> ResponseEntity.ok((Object) r))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                        ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "La sesión no es válida.")));
    }

    @PostMapping("/cerrar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cerrar(@Valid @RequestBody TokenRenovacion solicitud) {
        sesiones.cerrar(solicitud.refreshToken());
    }
}
