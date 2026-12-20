package cl.duoc.gamerevents.backend.comunidad;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ComentarioRepository extends JpaRepository<Comentario, Long> {

    @EntityGraph(attributePaths = "usuario")
    List<Comentario> findByEventoIdOrderByFechaCreacionDescIdDesc(Long eventoId);

    /** Comentarios de otras personas en los eventos que publicó un usuario. */
    @Query("""
            select c from Comentario c join fetch c.evento e join fetch c.usuario u
            where e.usuario.id = :usuarioId and u.id <> :usuarioId
            order by c.fechaCreacion desc, c.id desc""")
    List<Comentario> findEnEventosDe(Long usuarioId, Limit limite);
}
