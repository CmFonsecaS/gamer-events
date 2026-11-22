package cl.duoc.gamerevents.backend.evento;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EventoFotoRepository extends JpaRepository<EventoFoto, Long> {

    @Query("""
            select new cl.duoc.gamerevents.backend.evento.FotoInfo(f.id, f.url, f.descripcion, u.nombre)
            from EventoFoto f left join f.usuario u
            where f.evento.id = :eventoId
            order by f.orden, f.id""")
    List<FotoInfo> findInfoByEventoId(Long eventoId);

    @Query("""
            select new cl.duoc.gamerevents.backend.evento.FotoContenido(f.contenido, f.tipoContenido)
            from EventoFoto f
            where f.id = :fotoId and f.evento.id = :eventoId and f.contenido is not null""")
    Optional<FotoContenido> findContenido(Long eventoId, Long fotoId);

    long countByEventoId(Long eventoId);

    @Query("select coalesce(max(f.orden), 0) from EventoFoto f where f.evento.id = :eventoId")
    int maxOrden(Long eventoId);
}
