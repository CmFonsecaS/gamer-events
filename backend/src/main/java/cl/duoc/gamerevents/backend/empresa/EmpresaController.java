package cl.duoc.gamerevents.backend.empresa;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.Creado;
import cl.duoc.gamerevents.backend.empresa.EmpresaDtos.DatosMarca;
import cl.duoc.gamerevents.backend.empresa.EmpresaDtos.DatosPublicidad;
import cl.duoc.gamerevents.backend.empresa.EmpresaDtos.PanelEmpresa;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

/** API de las cuentas de empresa: marcas y publicidad propias (exige el permiso publicidad.gestionar). */
@RestController
@RequestMapping("/api/empresa")
@Validated
public class EmpresaController {

    private final EmpresaService service;

    public EmpresaController(EmpresaService service) {
        this.service = service;
    }

    @GetMapping
    public PanelEmpresa panel(@AuthenticationPrincipal Jwt jwt) {
        return service.panel(jwt.getSubject());
    }

    @PostMapping("/marcas")
    @ResponseStatus(HttpStatus.CREATED)
    public Creado crearMarca(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DatosMarca datos) {
        return new Creado(service.crearMarca(jwt.getSubject(), datos));
    }

    @PutMapping("/marcas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void actualizarMarca(@AuthenticationPrincipal Jwt jwt, @PathVariable @Positive Long id,
            @Valid @RequestBody DatosMarca datos) {
        service.actualizarMarca(jwt.getSubject(), id, datos);
    }

    @DeleteMapping("/marcas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarMarca(@AuthenticationPrincipal Jwt jwt, @PathVariable @Positive Long id) {
        service.eliminarMarca(jwt.getSubject(), id);
    }

    @PostMapping("/publicidades")
    @ResponseStatus(HttpStatus.CREATED)
    public Creado crearPublicidad(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DatosPublicidad datos) {
        return new Creado(service.crearPublicidad(jwt.getSubject(), datos));
    }

    @PutMapping("/publicidades/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void actualizarPublicidad(@AuthenticationPrincipal Jwt jwt, @PathVariable @Positive Long id,
            @Valid @RequestBody DatosPublicidad datos) {
        service.actualizarPublicidad(jwt.getSubject(), id, datos);
    }

    @DeleteMapping("/publicidades/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarPublicidad(@AuthenticationPrincipal Jwt jwt, @PathVariable @Positive Long id) {
        service.eliminarPublicidad(jwt.getSubject(), id);
    }

    @PostMapping(path = "/publicidades/{id}/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarImagen(@AuthenticationPrincipal Jwt jwt, @PathVariable @Positive Long id,
            @RequestParam("archivo") MultipartFile archivo) throws IOException {
        service.cambiarImagen(jwt.getSubject(), id, archivo.getBytes());
    }
}
