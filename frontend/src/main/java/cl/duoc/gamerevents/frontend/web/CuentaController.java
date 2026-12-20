package cl.duoc.gamerevents.frontend.web;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import cl.duoc.gamerevents.frontend.api.AccionRechazadaException;
import cl.duoc.gamerevents.frontend.api.ApiModels.CambiosPerfil;
import cl.duoc.gamerevents.frontend.api.ApiModels.DatosEmpresa;
import cl.duoc.gamerevents.frontend.api.ApiModels.NuevaCuenta;
import cl.duoc.gamerevents.frontend.api.ApiModels.PerfilActualizado;
import cl.duoc.gamerevents.frontend.api.BackendClient;
import cl.duoc.gamerevents.frontend.auth.GestorSesion;
import cl.duoc.gamerevents.frontend.auth.UsuarioSesion;
import cl.duoc.gamerevents.frontend.web.CuentaForms.PerfilForm;
import cl.duoc.gamerevents.frontend.web.CuentaForms.RegistroForm;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

/** Registro de jugadores y empresas (público) y perfil de la cuenta (privado). */
@Controller
public class CuentaController {

    private static final String VISTA_REGISTRO = "registro";

    private final BackendClient backend;
    private final GestorSesion gestorSesion;

    public CuentaController(BackendClient backend, GestorSesion gestorSesion) {
        this.backend = backend;
        this.gestorSesion = gestorSesion;
    }

    @GetMapping("/registro")
    public String registro(Model model) {
        return formulario(model, false);
    }

    @GetMapping("/registro/empresa")
    public String registroEmpresa(Model model) {
        return formulario(model, true);
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("form") RegistroForm form, BindingResult errores, Model model) {
        return registrar(form, errores, model, false);
    }

    @PostMapping("/registro/empresa")
    public String registrarEmpresa(@Valid @ModelAttribute("form") RegistroForm form, BindingResult errores,
            Model model) {
        if (form.empresa() == null || form.empresa().isBlank()) {
            errores.reject("empresa", "Escribe el nombre de la empresa.");
        }
        return registrar(form, errores, model, true);
    }

    @GetMapping("/perfil")
    public String perfil(@AuthenticationPrincipal UsuarioSesion usuario, Model model) {
        model.addAttribute("perfil", backend.perfil(Sesiones.token(usuario)));
        model.addAttribute("videojuegos", backend.filtros().videojuegos());
        return "perfil";
    }

    @PostMapping("/perfil")
    public String guardarPerfil(@Valid @ModelAttribute PerfilForm form, BindingResult errores,
            @AuthenticationPrincipal UsuarioSesion usuario, RedirectAttributes flash, HttpServletRequest request,
            HttpServletResponse response) {
        String token = Sesiones.token(usuario);
        return Acciones.ejecutar("/perfil", errores, flash, "Guardamos tu perfil.", () -> {
            PerfilActualizado r = backend.actualizarPerfil(new CambiosPerfil(form.username(), form.nombre(),
                    form.avatar(), form.juegos() == null ? List.of() : form.juegos(), form.avisarEventos(),
                    form.avisarComentarios(), form.avisarPromociones()), token);
            if (r.sesion() != null) {
                gestorSesion.reemplazar(r.sesion(), request, response);
            }
        });
    }

    private static String formulario(Model model, boolean esEmpresa) {
        model.addAttribute("form", new RegistroForm(null, null, null, null, null, null, null));
        model.addAttribute("esEmpresa", esEmpresa);
        return VISTA_REGISTRO;
    }

    /** Si algo falla se vuelve a mostrar el formulario con los datos escritos, salvo las contraseñas. */
    private String registrar(RegistroForm form, BindingResult errores, Model model, boolean esEmpresa) {
        if (!errores.hasErrors()) {
            try {
                backend.registrar(new NuevaCuenta(form.nombre(), form.email(), form.username(), form.password(),
                        esEmpresa ? new DatosEmpresa(form.empresa(), form.sitioWeb()) : null));
                return "redirect:/login?registrado";
            } catch (AccionRechazadaException e) {
                errores.reject("backend", e.getMessage());
            }
        }
        model.addAttribute("esEmpresa", esEmpresa);
        model.addAttribute("errores", Acciones.mensajes(errores));
        return VISTA_REGISTRO;
    }
}
