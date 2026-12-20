package cl.duoc.gamerevents.backend.evento;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface EventoRepository extends JpaRepository<Evento, Long>, JpaSpecificationExecutor<Evento> {

    @EntityGraph(attributePaths = {"videojuego", "categoria"})
    List<Evento> findAllByOrderByFechaPublicacionDesc(Pageable pageable);

    @EntityGraph(attributePaths = {"videojuego", "categoria"})
    List<Evento> findAllByOrderByInscritosDesc(Pageable pageable);

    /** Eventos que todavía no terminan, del más cercano al más lejano. */
    @EntityGraph(attributePaths = {"videojuego", "categoria"})
    List<Evento> findByFechaFinAfterOrderByFechaInicioAsc(LocalDateTime ahora, Pageable pageable);

    @EntityGraph(attributePaths = {"videojuego", "categoria"})
    List<Evento> findByDestacadoTrueAndFechaFinAfterOrderByFechaInicioAsc(LocalDateTime ahora, Pageable pageable);

    @EntityGraph(attributePaths = {"videojuego"})
    List<Evento> findByVideojuegoIdInAndFechaFinAfterOrderByFechaInicioAsc(Collection<Long> videojuegos,
            LocalDateTime ahora, Limit limite);

    long countByUsuarioIdAndFechaPublicacionAfter(Long usuarioId, LocalDateTime desde);

    /** Las fotos, videos, comentarios y demás datos del evento se eliminan en cascada en la base. */
    @Modifying
    @Query(value = "delete from evento where id = :id", nativeQuery = true)
    void eliminarPorId(Long id);

    @EntityGraph(attributePaths = {"videojuego", "categoria", "organizador", "usuario", "expositores"})
    Optional<Evento> findWithDetalleById(Long id);

    @Query("select distinct e.pais from Evento e order by e.pais")
    List<String> findPaises();

    @Query("select distinct e.ciudad from Evento e order by e.ciudad")
    List<String> findCiudades();
}
