package cl.duoc.gamerevents.backend.evento;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import cl.duoc.gamerevents.backend.RepositorioTest;

@RepositorioTest
class EventoRepositoryTests {

    @Autowired
    EventoRepository eventos;

    /** "Recientes" y "populares" dependen solo de un dato objetivo: fecha de publicación e inscritos. */
    @Test
    void recientesYPopularesSeOrdenanPorDatosObjetivos() {
        var pagina = PageRequest.of(0, 6);
        var fechas = eventos.findAllByOrderByFechaPublicacionDesc(pagina).stream()
                .map(Evento::getFechaPublicacion).toList();
        var inscritos = eventos.findAllByOrderByInscritosDesc(pagina).stream().map(Evento::getInscritos).toList();
        assertEquals(6, fechas.size());
        assertEquals(fechas.stream().sorted(Comparator.reverseOrder()).toList(), fechas);
        assertEquals(inscritos.stream().sorted(Comparator.reverseOrder()).toList(), inscritos);
    }

    @Test
    void detalleConOrganizador() {
        assertFalse(eventos.findWithDetalleById(1L).orElseThrow().getOrganizador().getNombre().isBlank());
        assertTrue(eventos.findWithDetalleById(99999L).isEmpty());
    }

    @Test
    void paisesYCiudadesSinRepetir() {
        for (List<String> lista : List.of(eventos.findPaises(), eventos.findCiudades())) {
            assertFalse(lista.isEmpty());
            assertEquals(lista.size(), new HashSet<>(lista).size());
        }
    }
}
