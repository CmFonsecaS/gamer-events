package cl.duoc.gamerevents.backend.empresa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import cl.duoc.gamerevents.backend.Datos;
import cl.duoc.gamerevents.backend.auth.Usuario;
import cl.duoc.gamerevents.backend.auth.UsuarioActual;
import cl.duoc.gamerevents.backend.comunidad.ImagenSegura;
import cl.duoc.gamerevents.backend.comunidad.LimiteAlcanzadoException;
import cl.duoc.gamerevents.backend.comunidad.NoEncontradoException;
import cl.duoc.gamerevents.backend.comunidad.SinPermisoException;
import cl.duoc.gamerevents.backend.comunidad.SolicitudInvalidaException;
import cl.duoc.gamerevents.backend.empresa.EmpresaDtos.DatosMarca;
import cl.duoc.gamerevents.backend.empresa.EmpresaDtos.DatosPublicidad;
import cl.duoc.gamerevents.backend.empresa.EmpresaDtos.PanelEmpresa;
import cl.duoc.gamerevents.backend.evento.EventoRepository;

class EmpresaServiceTests {

    private final UsuarioActual actual = mock(UsuarioActual.class);
    private final EmpresaRepository empresas = mock(EmpresaRepository.class);
    private final MarcaRepository marcas = mock(MarcaRepository.class);
    private final PublicidadRepository publicidades = mock(PublicidadRepository.class);
    private final PublicidadImagenRepository imagenes = mock(PublicidadImagenRepository.class);
    private final EventoRepository eventos = mock(EventoRepository.class);
    private final ImagenSegura imagenSegura = mock(ImagenSegura.class);
    private final EmpresaService service = new EmpresaService(actual, empresas, marcas, publicidades, imagenes,
            eventos, imagenSegura);

    private Empresa empresa;
    private Marca marca;
    private Publicidad publicidad;

    @BeforeEach
    void preparar() {
        Usuario u = Datos.usuario(5L, "marca", "EMPRESA", true);
        empresa = Datos.con(new Empresa(u, "Gamer Brands", "https://gb.example"), "id", 1L);
        marca = Datos.con(new Marca(empresa), "id", 2L);
        marca.actualizar("Tienda", "Periféricos", null, List.of(Datos.evento(1L)));
        publicidad = Datos.con(new Publicidad(marca), "id", 3L);
        publicidad.actualizar(marca, "Oferta", "20%", true, Set.of(Seccion.INICIO));
        when(actual.exigir("marca")).thenReturn(u);
        when(actual.exigir("jugador")).thenReturn(Datos.usuario(9L, "jugador", "USER", true));
        when(empresas.findByUsuarioId(5L)).thenReturn(Optional.of(empresa));
        when(marcas.findByIdAndEmpresaId(2L, 1L)).thenReturn(Optional.of(marca));
        when(publicidades.findByIdAndMarcaEmpresaId(3L, 1L)).thenReturn(Optional.of(publicidad));
        when(marcas.save(any())).thenAnswer(i -> Datos.con(i.getArgument(0), "id", 20L));
        when(publicidades.save(any())).thenAnswer(i -> Datos.con(i.getArgument(0), "id", 30L));
        when(eventos.findAllById(Set.of(1L))).thenReturn(List.of(Datos.evento(1L)));
        when(eventos.findAllById(Set.of(99L))).thenReturn(List.of());
    }

    private static DatosMarca datosMarca(long evento) {
        return new DatosMarca(" Nueva ", "Descripción", "https://nueva.example", Set.of(evento));
    }

    private static DatosPublicidad datosPublicidad(long marcaId) {
        return new DatosPublicidad(marcaId, "Título", "Texto", false, Set.of(Seccion.EVENTO, Seccion.COMUNIDAD));
    }

    @Test
    void elPanelMuestraSoloLoPropio() {
        when(marcas.findByEmpresaIdOrderByNombreAsc(1L)).thenReturn(List.of(marca));
        when(publicidades.findByMarcaEmpresaIdOrderByIdAsc(1L)).thenReturn(List.of(publicidad));
        when(eventos.findByFechaFinAfterOrderByFechaInicioAsc(any(), any())).thenReturn(List.of(Datos.evento(1L)));
        PanelEmpresa p = service.panel("marca");
        assertEquals("Gamer Brands", p.nombre());
        assertEquals(List.of(1L), p.marcas().get(0).eventos());
        assertEquals("Tienda", p.publicidades().get(0).marca());
        assertEquals("Copa Andes", p.eventos().get(0).nombre());
        assertEquals(4, p.secciones().size());
    }

    @Test
    void sinEmpresaNoHayAcceso() {
        assertThrows(SinPermisoException.class, () -> service.panel("jugador"));
    }

    @Test
    void gestionaMarcas() {
        assertEquals(20L, service.crearMarca("marca", datosMarca(1L)));
        service.actualizarMarca("marca", 2L, datosMarca(1L));
        assertEquals("Nueva", marca.getNombre());
        service.eliminarMarca("marca", 2L);
        verify(marcas).delete(marca);
        DatosMarca inexistente = datosMarca(99L);
        assertThrows(SolicitudInvalidaException.class, () -> service.crearMarca("marca", inexistente));
    }

    @Test
    void gestionaPublicidad() {
        assertEquals(30L, service.crearPublicidad("marca", datosPublicidad(2L)));
        service.actualizarPublicidad("marca", 3L, datosPublicidad(2L));
        assertFalse(publicidad.isActivo());
        assertEquals(Set.of(Seccion.EVENTO, Seccion.COMUNIDAD), publicidad.getSecciones());
        service.eliminarPublicidad("marca", 3L);
        verify(publicidades).delete(publicidad);
    }

    @Test
    void laImagenSeValidaAntesDeGuardarla() {
        byte[] archivo = {1};
        when(imagenSegura.validarYLimpiar(archivo)).thenReturn(new ImagenSegura.Imagen(new byte[] {7}, "image/png"));
        service.cambiarImagen("marca", 3L, archivo);
        assertEquals("/publicidad/3/imagen", publicidad.getImagen());
        verify(imagenes).save(any());
    }

    /** Los identificadores de otra empresa responden como si no existieran. */
    @Test
    void noSePuedeTocarLoAjeno() {
        DatosMarca m = datosMarca(1L);
        DatosPublicidad propia = datosPublicidad(2L);
        DatosPublicidad ajena = datosPublicidad(8L);
        assertThrows(NoEncontradoException.class, () -> service.actualizarMarca("marca", 8L, m));
        assertThrows(NoEncontradoException.class, () -> service.eliminarMarca("marca", 8L));
        assertThrows(NoEncontradoException.class, () -> service.crearPublicidad("marca", ajena));
        assertThrows(NoEncontradoException.class, () -> service.actualizarPublicidad("marca", 8L, propia));
        assertThrows(NoEncontradoException.class, () -> service.eliminarPublicidad("marca", 8L));
        assertThrows(NoEncontradoException.class, () -> service.cambiarImagen("marca", 8L, new byte[1]));
        verify(marcas, never()).delete(any());
        verify(publicidades, never()).delete(any());
        verify(imagenes, never()).save(any());
    }

    @Test
    void respetaLosLimites() {
        when(marcas.findByEmpresaIdOrderByNombreAsc(1L))
                .thenReturn(Collections.nCopies(EmpresaService.MAX_MARCAS, marca));
        when(publicidades.countByMarcaEmpresaId(1L)).thenReturn((long) EmpresaService.MAX_PUBLICIDADES);
        DatosMarca m = datosMarca(1L);
        DatosPublicidad p = datosPublicidad(2L);
        assertThrows(LimiteAlcanzadoException.class, () -> service.crearMarca("marca", m));
        assertThrows(LimiteAlcanzadoException.class, () -> service.crearPublicidad("marca", p));
    }
}
