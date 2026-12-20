package cl.duoc.gamerevents.backend.evento;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.gamerevents.backend.evento.EventoDtos.EventoDetalle;
import cl.duoc.gamerevents.backend.evento.EventoDtos.EventoResumen;
import cl.duoc.gamerevents.backend.evento.EventoDtos.Filtros;
import cl.duoc.gamerevents.backend.evento.EventoDtos.Inicio;
import cl.duoc.gamerevents.backend.evento.EventoDtos.Opcion;

/**
 * Fachada (patrón Facade) del dominio de eventos: los controladores REST solo usan este servicio,
 * que coordina los repositorios y convierte las entidades en DTO (nunca se exponen entidades JPA).
 */
@Service
@Transactional(readOnly = true)
public class EventoService {

    private static final int DESTACADOS = 6;
    private static final int MAX_RESULTADOS = 50;

    private final EventoRepository eventos;
    private final VideojuegoRepository videojuegos;
    private final CategoriaRepository categorias;
    private final EventoFotoRepository fotos;

    public EventoService(EventoRepository eventos, VideojuegoRepository videojuegos,
            CategoriaRepository categorias, EventoFotoRepository fotos) {
        this.fotos = fotos;
        this.eventos = eventos;
        this.videojuegos = videojuegos;
        this.categorias = categorias;
    }

    public Inicio inicio() {
        PageRequest top = PageRequest.of(0, DESTACADOS);
        LocalDateTime ahora = LocalDateTime.now();
        return new Inicio(
                eventos.findByFechaFinAfterOrderByFechaInicioAsc(ahora, top).stream()
                        .map(EventoResumen::de).toList(),
                eventos.findByDestacadoTrueAndFechaFinAfterOrderByFechaInicioAsc(ahora, top).stream()
                        .map(EventoResumen::de).toList(),
                eventos.findAllByOrderByFechaPublicacionDesc(top).stream().map(EventoResumen::de).toList(),
                eventos.findAllByOrderByInscritosDesc(top).stream().map(EventoResumen::de).toList());
    }

    public List<EventoResumen> buscar(FiltroBusqueda filtro) {
        PageRequest pagina = PageRequest.of(0, MAX_RESULTADOS, Sort.by("fechaInicio").ascending());
        return eventos.findAll(EventoSpecs.desdeFiltro(filtro), pagina).stream().map(EventoResumen::de).toList();
    }

    public Optional<EventoDetalle> detalle(Long id) {
        return eventos.findWithDetalleById(id).map(e -> EventoDetalle.de(e, fotos.findInfoByEventoId(id)));
    }

    public Optional<FotoContenido> portada(Long id) {
        return fotos.findPortada(id, Limit.of(1)).stream().findFirst();
    }

    public Filtros filtros() {
        return new Filtros(
                videojuegos.findAllByOrderByNombreAsc().stream().map(v -> new Opcion(v.getId(), v.getNombre())).toList(),
                categorias.findAllByOrderByNombreAsc().stream().map(c -> new Opcion(c.getId(), c.getNombre())).toList(),
                eventos.findPaises(),
                eventos.findCiudades(),
                List.of(Modalidad.values()));
    }
}
