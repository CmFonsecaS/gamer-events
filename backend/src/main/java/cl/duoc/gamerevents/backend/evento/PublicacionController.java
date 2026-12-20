package cl.duoc.gamerevents.backend.evento;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.Creado;
import cl.duoc.gamerevents.backend.evento.PublicacionDtos.Destacado;
import cl.duoc.gamerevents.backend.evento.PublicacionDtos.NuevoEvento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

/** API privada para publicar eventos, eliminarlos y elegir los destacados (permisos en SecurityConfig). */
@RestController
@RequestMapping("/api/eventos")
@Validated
public class PublicacionController {

    private final PublicacionService service;

    public PublicacionController(PublicacionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Creado publicar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NuevoEvento evento) {
        return new Creado(service.publicar(jwt.getSubject(), evento));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable @Positive Long id, @AuthenticationPrincipal Jwt jwt) {
        service.eliminar(id, jwt.getSubject());
    }

    @PutMapping("/{id}/destacado")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void destacar(@PathVariable @Positive Long id, @Valid @RequestBody Destacado cambio) {
        service.destacar(id, cambio.destacado());
    }
}
