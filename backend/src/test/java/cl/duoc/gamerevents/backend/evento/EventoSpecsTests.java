package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import cl.duoc.gamerevents.backend.RepositorioTest;

@RepositorioTest
class EventoSpecsTests {

    @Autowired
    EventoRepository eventos;

    private List<Evento> buscar(FiltroBusqueda f) {
        return eventos.findAll(EventoSpecs.desdeFiltro(f));
    }

    private List<Evento> porNombre(String nombre) {
        return buscar(new FiltroBusqueda(nombre, null, null, null, null, null, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void sinFiltrosDevuelveTodosLosEventos(String vacio) {
        assertEquals(eventos.count(), buscar(new FiltroBusqueda(vacio, null, null, vacio, null, null, null)).size());
        assertEquals(eventos.count(), porNombre(null).size());
    }

    @Test
    void cadaFiltroDevuelveSoloLoPedido() {
        Evento e = eventos.findById(1L).orElseThrow();
        var dia = e.getFechaInicio().toLocalDate();
        var todos = new FiltroBusqueda(e.getNombre().toUpperCase(), e.getVideojuego().getId(),
                e.getCategoria().getId(), e.getCiudad(), dia, dia, e.getModalidad());
        assertEquals(List.of(1L), buscar(todos).stream().map(Evento::getId).toList());
    }

    /** Ningún país queda fuera: cada uno se puede buscar y devuelve sus eventos. */
    @Test
    void todosLosPaisesSePuedenBuscar() {
        for (String pais : eventos.findPaises()) {
            List<Evento> encontrados = buscar(new FiltroBusqueda(null, null, null, pais, null, null, null));
            assertFalse(encontrados.isEmpty(), pais);
            assertTrue(encontrados.stream().anyMatch(e -> e.getPais().equals(pais)), pais);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"%", "_", "\\", "' OR '1'='1"})
    void losComodinesYLaInyeccionSqlSonTextoLiteral(String texto) {
        assertTrue(porNombre(texto).isEmpty());
    }
}
