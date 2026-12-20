package cl.duoc.gamerevents.backend.empresa;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import cl.duoc.gamerevents.backend.empresa.EmpresaDtos.Aviso;

public interface PublicidadRepository extends JpaRepository<Publicidad, Long> {

    @EntityGraph(attributePaths = {"marca", "secciones"})
    List<Publicidad> findByMarcaEmpresaIdOrderByIdAsc(Long empresaId);

    /** Busca la publicidad solo entre las de la empresa indicada. */
    Optional<Publicidad> findByIdAndMarcaEmpresaId(Long id, Long empresaId);

    long countByMarcaEmpresaId(Long empresaId);

    /** Publicidad activa de una sección del sitio. */
    @Query("""
            select new cl.duoc.gamerevents.backend.empresa.EmpresaDtos$Aviso(p.titulo, p.texto, p.imagen, m.nombre, m.sitioWeb)
            from Publicidad p join p.marca m
            where p.activo = true and :seccion member of p.secciones
            order by p.id""")
    List<Aviso> findActivasDe(Seccion seccion, Limit limite);

    /** En el detalle de un evento solo se muestra la publicidad de las marcas presentes en él. */
    @Query("""
            select new cl.duoc.gamerevents.backend.empresa.EmpresaDtos$Aviso(p.titulo, p.texto, p.imagen, m.nombre, m.sitioWeb)
            from Publicidad p join p.marca m join m.eventos e
            where p.activo = true and e.id = :eventoId
              and cl.duoc.gamerevents.backend.empresa.Seccion.EVENTO member of p.secciones
            order by p.id""")
    List<Aviso> findActivasDeEvento(Long eventoId, Limit limite);
}
