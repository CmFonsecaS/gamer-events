package cl.duoc.gamerevents.backend.registro;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.gamerevents.backend.comunidad.ComunidadDtos.Creado;
import cl.duoc.gamerevents.backend.registro.RegistroDtos.NuevaCuenta;
import jakarta.validation.Valid;

/** Registro público de jugadores y empresas. */
@RestController
public class RegistroController {

    private final RegistroService service;

    public RegistroController(RegistroService service) {
        this.service = service;
    }

    @PostMapping("/api/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public Creado registrar(@Valid @RequestBody NuevaCuenta cuenta) {
        return new Creado(service.registrar(cuenta));
    }
}
