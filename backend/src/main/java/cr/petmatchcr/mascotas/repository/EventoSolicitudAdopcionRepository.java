package cr.petmatchcr.mascotas.repository;

import cr.petmatchcr.mascotas.model.EventoSolicitudAdopcion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EventoSolicitudAdopcionRepository extends JpaRepository<EventoSolicitudAdopcion, UUID> {
    List<EventoSolicitudAdopcion> findBySolicitudAdopcionIdOrderByCreadoEnAscIdAsc(UUID solicitudAdopcionId);
}
