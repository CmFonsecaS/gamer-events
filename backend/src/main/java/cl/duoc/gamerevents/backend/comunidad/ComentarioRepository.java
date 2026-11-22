package cl.duoc.gamerevents.backend.comunidad;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ComentarioRepository extends JpaRepository<Comentario, Long> {

    @EntityGraph(attributePaths = "usuario")
    List<Comentario> findByEventoIdOrderByFechaCreacionDescIdDesc(Long eventoId);
}
