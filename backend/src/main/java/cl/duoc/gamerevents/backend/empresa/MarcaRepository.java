package cl.duoc.gamerevents.backend.empresa;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import cl.duoc.gamerevents.backend.empresa.EmpresaDtos.MarcaPresente;

public interface MarcaRepository extends JpaRepository<Marca, Long> {

    List<Marca> findByEmpresaIdOrderByNombreAsc(Long empresaId);

    /** Busca la marca solo entre las de la empresa indicada. */
    Optional<Marca> findByIdAndEmpresaId(Long id, Long empresaId);

    @Query("""
            select new cl.duoc.gamerevents.backend.empresa.EmpresaDtos$MarcaPresente(m.nombre, m.descripcion, m.sitioWeb)
            from Marca m join m.eventos e where e.id = :eventoId order by m.nombre""")
    List<MarcaPresente> findPresentesEn(Long eventoId);
}
