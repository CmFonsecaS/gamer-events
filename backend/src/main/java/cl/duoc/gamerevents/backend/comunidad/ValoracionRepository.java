package cl.duoc.gamerevents.backend.comunidad;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ValoracionRepository extends JpaRepository<Valoracion, Valoracion.Clave> {

    @Query("""
            select new cl.duoc.gamerevents.backend.comunidad.ResumenValoracion(avg(v.puntaje), count(v))
            from Valoracion v where v.clave.eventoId = :eventoId""")
    ResumenValoracion resumen(Long eventoId);
}
