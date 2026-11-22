package cl.duoc.gamerevents.backend.comunidad;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompartidoRepository extends JpaRepository<Compartido, Long> {

    @EntityGraph(attributePaths = {"usuario", "evento", "evento.videojuego"})
    List<Compartido> findAllByOrderByFechaCreacionDescIdDesc(Pageable pageable);

    long countByEventoId(Long eventoId);
}
