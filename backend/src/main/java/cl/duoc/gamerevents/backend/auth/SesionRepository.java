package cl.duoc.gamerevents.backend.auth;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface SesionRepository extends JpaRepository<Sesion, String> {

    /** Bloquea la fila: dos renovaciones simultáneas con el mismo token no pueden aceptarse a la vez. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sesion s where s.id = :id")
    Optional<Sesion> findParaActualizar(String id);

    @Query("""
            select count(s) from Sesion s
            where s.id = :id and s.revocada = false and s.expira > :ahora
              and s.usuario.username = :username and s.usuario.activo = true""")
    long contarVigentes(String id, String username, LocalDateTime ahora);

    @Modifying
    @Query("update Sesion s set s.revocada = true where s.usuario.id = :usuarioId and s.revocada = false")
    int revocarTodas(Long usuarioId);

    @Modifying
    @Query("delete from Sesion s where s.usuario.id = :usuarioId and s.expira < :limite")
    int eliminarVencidas(Long usuarioId, LocalDateTime limite);
}
