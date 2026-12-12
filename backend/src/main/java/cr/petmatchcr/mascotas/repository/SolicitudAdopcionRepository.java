package cr.petmatchcr.mascotas.repository;

import cr.petmatchcr.mascotas.model.SolicitudAdopcion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SolicitudAdopcionRepository extends JpaRepository<SolicitudAdopcion, UUID> {
    List<SolicitudAdopcion> findByAdoptanteUsuarioId(UUID usuarioId);

    List<SolicitudAdopcion> findByOrganizacionIdOrderBySolicitudAdopcionIdAsc(UUID organizacionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SolicitudAdopcion s WHERE s.solicitudAdopcionId = :id")
    Optional<SolicitudAdopcion> bloquearPorId(@Param("id") UUID id);

    @Query("""
        SELECT s
        FROM SolicitudAdopcion s
        WHERE s.adoptanteUsuarioId = :usuarioId
        AND s.mascotaId = :mascotaId
        AND s.estado IN ('ENVIADA', 'EN_REVISION', 'APROBADA')
        """)

    Optional<SolicitudAdopcion> buscarActiva(@Param("usuarioId") UUID usuarioId, @Param("mascotaId") UUID mascotaId);
}
