package cl.duoc.gamerevents.backend.registro;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.gamerevents.backend.auth.Usuario;
import cl.duoc.gamerevents.backend.auth.UsuarioRepository;
import cl.duoc.gamerevents.backend.common.TextoSeguro;
import cl.duoc.gamerevents.backend.comunidad.SolicitudInvalidaException;
import cl.duoc.gamerevents.backend.empresa.Empresa;
import cl.duoc.gamerevents.backend.empresa.EmpresaRepository;
import cl.duoc.gamerevents.backend.perfil.Perfil;
import cl.duoc.gamerevents.backend.perfil.PerfilRepository;
import cl.duoc.gamerevents.backend.registro.RegistroDtos.DatosEmpresa;
import cl.duoc.gamerevents.backend.registro.RegistroDtos.NuevaCuenta;

/**
 * Crea cuentas de jugador o de empresa. El rol lo decide el servidor según el tipo de registro: nunca
 * se lee de la solicitud, y por aquí no se puede crear una cuenta ADMIN.
 */
@Service
public class RegistroService {

    private static final Logger log = LoggerFactory.getLogger(RegistroService.class);

    private final UsuarioRepository usuarios;
    private final PerfilRepository perfiles;
    private final EmpresaRepository empresas;
    private final PasswordEncoder passwordEncoder;

    public RegistroService(UsuarioRepository usuarios, PerfilRepository perfiles, EmpresaRepository empresas,
            PasswordEncoder passwordEncoder) {
        this.usuarios = usuarios;
        this.perfiles = perfiles;
        this.empresas = empresas;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Long registrar(NuevaCuenta cuenta) {
        String email = cuenta.email().trim().toLowerCase(Locale.ROOT);
        PoliticaContrasena.exigir(cuenta.password(), cuenta.username(), email);
        if (usuarios.existsByUsername(cuenta.username())) {
            throw new SolicitudInvalidaException("Ese nombre de usuario ya está en uso.");
        }
        if (usuarios.existsByEmail(email)) {
            throw new SolicitudInvalidaException("Ya existe una cuenta con ese correo.");
        }
        DatosEmpresa datos = cuenta.empresa();
        Usuario usuario = usuarios.save(new Usuario(cuenta.username(), passwordEncoder.encode(cuenta.password()),
                TextoSeguro.limpiar(cuenta.nombre(), false), email,
                datos == null ? Usuario.ROL_USER : Usuario.ROL_EMPRESA));
        perfiles.save(new Perfil(usuario.getId()));
        if (datos != null) {
            registrarEmpresa(usuario, datos);
        }
        log.info("Cuenta creada id={} rol={}", usuario.getId(), usuario.getRol());
        return usuario.getId();
    }

    private void registrarEmpresa(Usuario usuario, DatosEmpresa datos) {
        String nombre = TextoSeguro.limpiar(datos.nombre(), false);
        if (empresas.existsByNombre(nombre)) {
            throw new SolicitudInvalidaException("Ya existe una empresa con ese nombre.");
        }
        empresas.save(new Empresa(usuario, nombre, TextoSeguro.enlace(datos.sitioWeb())));
    }
}
