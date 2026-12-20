package cl.duoc.gamerevents.backend.registro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;

import cl.duoc.gamerevents.backend.Datos;
import cl.duoc.gamerevents.backend.auth.Usuario;
import cl.duoc.gamerevents.backend.auth.UsuarioRepository;
import cl.duoc.gamerevents.backend.comunidad.SolicitudInvalidaException;
import cl.duoc.gamerevents.backend.empresa.Empresa;
import cl.duoc.gamerevents.backend.empresa.EmpresaRepository;
import cl.duoc.gamerevents.backend.perfil.PerfilRepository;
import cl.duoc.gamerevents.backend.registro.RegistroDtos.DatosEmpresa;
import cl.duoc.gamerevents.backend.registro.RegistroDtos.NuevaCuenta;

class RegistroServiceTests {

    private static final String CLAVE = "Torneo#Final27";

    private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
    private final PerfilRepository perfiles = mock(PerfilRepository.class);
    private final EmpresaRepository empresas = mock(EmpresaRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final RegistroService service = new RegistroService(usuarios, perfiles, empresas, encoder);

    @BeforeEach
    void preparar() {
        when(encoder.encode(CLAVE)).thenReturn("hash");
        when(usuarios.save(any())).thenAnswer(i -> Datos.con(i.getArgument(0), "id", 20L));
    }

    private static NuevaCuenta cuenta(DatosEmpresa empresa) {
        return new NuevaCuenta(" Ana Pérez ", "Ana@Example.com", "anap", CLAVE, empresa);
    }

    @Test
    void unJugadorQuedaConRolUserClaveCifradaYPerfil() {
        assertEquals(20L, service.registrar(cuenta(null)));
        ArgumentCaptor<Usuario> u = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(u.capture());
        assertEquals("USER", u.getValue().getRol());
        assertEquals("hash", u.getValue().getPasswordHash());
        assertEquals("ana@example.com", u.getValue().getEmail());
        assertEquals("Ana Pérez", u.getValue().getNombre());
        verify(perfiles).save(any());
        verify(empresas, never()).save(any());
    }

    @Test
    void unaEmpresaQuedaConRolEmpresa() {
        service.registrar(cuenta(new DatosEmpresa("Mi Marca", "https://marca.example")));
        ArgumentCaptor<Empresa> e = ArgumentCaptor.forClass(Empresa.class);
        verify(empresas).save(e.capture());
        assertEquals("EMPRESA", e.getValue().getUsuario().getRol());
        assertEquals("https://marca.example", e.getValue().getSitioWeb());
    }

    @Test
    void noSeRepitenUsuarioCorreoNiEmpresa() {
        NuevaCuenta empresa = cuenta(new DatosEmpresa("Mi Marca", null));
        when(empresas.existsByNombre("Mi Marca")).thenReturn(true);
        assertThrows(SolicitudInvalidaException.class, () -> service.registrar(empresa));
        NuevaCuenta jugador = cuenta(null);
        when(usuarios.existsByEmail("ana@example.com")).thenReturn(true);
        assertThrows(SolicitudInvalidaException.class, () -> service.registrar(jugador));
        when(usuarios.existsByUsername("anap")).thenReturn(true);
        assertThrows(SolicitudInvalidaException.class, () -> service.registrar(jugador));
    }

    @Test
    void laClaveNoApareceAlImprimir() {
        assertFalse(cuenta(null).toString().contains(CLAVE));
    }
}
