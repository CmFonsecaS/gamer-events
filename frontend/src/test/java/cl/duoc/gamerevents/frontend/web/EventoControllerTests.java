package cl.duoc.gamerevents.frontend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.BindingResult;

import cl.duoc.gamerevents.frontend.api.ApiModels.EventoDetalle;
import cl.duoc.gamerevents.frontend.api.ApiModels.EventoResumen;
import cl.duoc.gamerevents.frontend.api.BackendClient;
import cl.duoc.gamerevents.frontend.api.SesionExpiradaException;
import cl.duoc.gamerevents.frontend.auth.UsuarioSesion;

class EventoControllerTests {

    private final BackendClient backend = mock(BackendClient.class);
    private final EventoController controller =
            new EventoController(backend, new RedesSociales("https://gamer.example"));
    private final BusquedaForm form = new BusquedaForm();
    private final BindingResult errores = new BeanPropertyBindingResult(form, "busqueda");
    private final ExtendedModelMap model = new ExtendedModelMap();

    private static UsuarioSesion sesion(int segundos) {
        return new UsuarioSesion("ana", "Ana", "USER", "jwt", Instant.now().plusSeconds(segundos), "r");
    }

    @Test
    void buscaConLosFiltrosValidos() {
        when(backend.buscar(form)).thenReturn(new EventoResumen[0]);
        assertEquals("eventos", controller.buscar(form, errores, model));
        assertEquals(false, model.get("invalido"));
        verify(backend).buscar(form);
    }

    @Test
    void conFiltrosInvalidosNoConsultaResultados() {
        errores.reject("x");
        assertEquals("eventos", controller.buscar(form, errores, model));
        assertEquals(true, model.get("invalido"));
        assertEquals(List.of(), model.get("resultados"));
        verify(backend, never()).buscar(any());
    }

    @Test
    void elDetalleUsaElTokenDeLaSesion() {
        EventoDetalle evento = mock(EventoDetalle.class);
        when(evento.nombre()).thenReturn("Copa");
        when(backend.detalle(1, "jwt")).thenReturn(evento);
        assertEquals("detalle", controller.detalle(1, sesion(60), model));
        assertSame(evento, model.get("evento"));
        assertEquals("https://gamer.example/eventos/1", model.get("enlaceEvento"));
    }

    @Test
    void sinSesionOConTokenVencidoNoConsultaAlBackend() {
        UsuarioSesion vencida = sesion(-1);
        assertThrows(SesionExpiradaException.class, () -> controller.detalle(1, null, model));
        assertThrows(SesionExpiradaException.class, () -> controller.detalle(1, vencida, model));
        verifyNoInteractions(backend);
    }
}
