package cr.petmatchcr.acceso;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import cr.petmatchcr.acceso.api.AuditoriaApi;
import cr.petmatchcr.acceso.services.AuditoriaAdopcionService;
import cr.petmatchcr.acceso.entities.ResultadoAuditoria;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Pruebas de auditoria de adopciones.
 */
class AuditoriaAdopcionTest {

    private final AuditoriaApi auditoria = mock(AuditoriaApi.class);
    private final AuditoriaAdopcionService servicio = new AuditoriaAdopcionService(auditoria);

    @Test
    void registrarAprobacion() {
        UUID actor = UUID.randomUUID();
        UUID solicitud = UUID.randomUUID();
        servicio.registrarDecision(actor, solicitud, true);
        verify(auditoria).registrarEventoSensible(argThat(e ->
                e.tipoEvento().equals("ADOPCION_APROBADA")
                && e.actorUsuarioId().equals(actor)
                && e.recursoId().equals(solicitud)
                && e.resultado() == ResultadoAuditoria.EXITO));
    }

    @Test
    void registrarRechazo() {
        UUID actor = UUID.randomUUID();
        UUID solicitud = UUID.randomUUID();
        servicio.registrarDecision(actor, solicitud, false);
        verify(auditoria).registrarEventoSensible(argThat(e ->
                e.tipoEvento().equals("ADOPCION_RECHAZADA")
                && e.actorUsuarioId().equals(actor)
                && e.recursoId().equals(solicitud)
                && e.resultado() == ResultadoAuditoria.EXITO));
    }
}