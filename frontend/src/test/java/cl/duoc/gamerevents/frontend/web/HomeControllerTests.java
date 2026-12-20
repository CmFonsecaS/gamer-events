package cl.duoc.gamerevents.frontend.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;

import cl.duoc.gamerevents.frontend.api.ApiModels.Inicio;
import cl.duoc.gamerevents.frontend.api.BackendClient;

class HomeControllerTests {

    @Test
    void muestraLosDatosDelBackend() {
        BackendClient backend = mock(BackendClient.class);
        Inicio inicio = new Inicio(List.of(), List.of(), List.of(), List.of());
        when(backend.inicio()).thenReturn(inicio);
        var model = new ExtendedModelMap();
        assertEquals("index", new HomeController(backend).inicio(model));
        assertSame(inicio, model.get("inicio"));
    }
}
