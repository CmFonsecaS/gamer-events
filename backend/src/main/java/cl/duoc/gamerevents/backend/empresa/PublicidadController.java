package cl.duoc.gamerevents.backend.empresa;

import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.gamerevents.backend.comunidad.NoEncontradoException;
import cl.duoc.gamerevents.backend.empresa.EmpresaDtos.Aviso;
import cl.duoc.gamerevents.backend.empresa.EmpresaDtos.PresenciaEvento;
import jakarta.validation.constraints.Positive;

/** Publicidad que ven los visitantes en cada sección, y marcas presentes en un evento. */
@RestController
@Validated
public class PublicidadController {

    private static final Limit MAX_POR_SECCION = Limit.of(6);

    private final PublicidadRepository publicidades;
    private final PublicidadImagenRepository imagenes;
    private final MarcaRepository marcas;

    public PublicidadController(PublicidadRepository publicidades, PublicidadImagenRepository imagenes,
            MarcaRepository marcas) {
        this.publicidades = publicidades;
        this.imagenes = imagenes;
        this.marcas = marcas;
    }

    @GetMapping("/api/publico/publicidad")
    public List<Aviso> deSeccion(@RequestParam Seccion seccion) {
        return publicidades.findActivasDe(seccion, MAX_POR_SECCION);
    }

    @GetMapping("/api/publico/publicidad/{id}/imagen")
    public ResponseEntity<byte[]> imagen(@PathVariable @Positive Long id) {
        return imagenes.findById(id).map(i -> i.comoFoto().comoRespuesta())
                .orElseThrow(NoEncontradoException::new);
    }

    @GetMapping("/api/eventos/{id}/marcas")
    public PresenciaEvento enEvento(@PathVariable @Positive Long id) {
        return new PresenciaEvento(marcas.findPresentesEn(id), publicidades.findActivasDeEvento(id, MAX_POR_SECCION));
    }
}
