package cl.duoc.gamerevents.backend.comunidad;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.CompartidoDto;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.ComunidadEvento;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.Creado;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.NuevaValoracion;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.NuevoComentario;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.NuevoCompartido;
import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.NuevoVideo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * API privada de comunidad. Todas las rutas exigen un JWT válido (ver SecurityConfig); el usuario que
 * realiza la acción es siempre el "sub" del token.
 */
@RestController
@Validated
public class ComunidadController {

    private final ComunidadService service;

    public ComunidadController(ComunidadService service) {
        this.service = service;
    }

    @GetMapping("/api/eventos/{id}/comunidad")
    public ComunidadEvento comunidad(@PathVariable @Positive Long id, @AuthenticationPrincipal Jwt jwt) {
        return service.deEvento(id, jwt.getSubject());
    }

    @GetMapping("/api/comunidad/compartidos")
    public List<CompartidoDto> muro() {
        return service.muro();
    }

    /** Entrega la imagen con su tipo validado; el navegador no debe intentar adivinar otro tipo. */
    @GetMapping("/api/eventos/{id}/fotos/{fotoId}")
    public ResponseEntity<byte[]> foto(@PathVariable @Positive Long id, @PathVariable @Positive Long fotoId) {
        return service.fotoSubida(id, fotoId)
                .map(f -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(f.tipoContenido()))
                        .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)).cachePrivate())
                        .header("X-Content-Type-Options", "nosniff")
                        .body(f.contenido()))
                .orElseThrow(NoEncontradoException::new);
    }

    @PostMapping(path = "/api/eventos/{id}/fotos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Creado subirFoto(@PathVariable @Positive Long id, @AuthenticationPrincipal Jwt jwt,
            @RequestParam("archivo") MultipartFile archivo,
            @RequestParam("descripcion") @NotBlank @Size(max = 150) String descripcion) throws IOException {
        if (archivo.getSize() > ImagenSegura.MAX_BYTES) {
            throw new SolicitudInvalidaException("La imagen supera el tamaño máximo de 3 MB.");
        }
        return new Creado(service.agregarFoto(id, jwt.getSubject(), archivo.getBytes(), descripcion));
    }

    @PostMapping(path = "/api/eventos/{id}/videos", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Creado agregarVideo(@PathVariable @Positive Long id, @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody NuevoVideo video) {
        return new Creado(service.agregarVideo(id, jwt.getSubject(), video.url(), video.titulo()));
    }

    @PostMapping(path = "/api/eventos/{id}/comentarios", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Creado comentar(@PathVariable @Positive Long id, @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody NuevoComentario comentario) {
        return new Creado(service.comentar(id, jwt.getSubject(), comentario.texto()));
    }

    @DeleteMapping("/api/eventos/{id}/comentarios/{comentarioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarComentario(@PathVariable @Positive Long id, @PathVariable @Positive Long comentarioId,
            @AuthenticationPrincipal Jwt jwt) {
        service.eliminarComentario(id, comentarioId, jwt.getSubject());
    }

    @PutMapping(path = "/api/eventos/{id}/valoracion", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void valorar(@PathVariable @Positive Long id, @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody NuevaValoracion valoracion) {
        service.valorar(id, jwt.getSubject(), valoracion.puntaje());
    }

    @PostMapping(path = "/api/eventos/{id}/compartidos", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Creado compartir(@PathVariable @Positive Long id, @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody NuevoCompartido compartido) {
        return new Creado(service.compartir(id, jwt.getSubject(), compartido.mensaje()));
    }
}
