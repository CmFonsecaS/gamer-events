package cl.duoc.gamerevents.backend.comunidad;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventoVideoRepository extends JpaRepository<EventoVideo, Long> {

    @EntityGraph(attributePaths = "usuario")
    List<EventoVideo> findByEventoIdOrderByIdAsc(Long eventoId);

    long countByEventoId(Long eventoId);
}
