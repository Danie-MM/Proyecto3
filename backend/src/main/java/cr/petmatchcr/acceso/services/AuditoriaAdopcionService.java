package cr.petmatchcr.acceso.services;

import java.util.UUID;
import cr.petmatchcr.acceso.api.AuditoriaApi;
import cr.petmatchcr.acceso.dto.EventoAuditoriaRequest;
import cr.petmatchcr.acceso.entities.TipoActor;
import cr.petmatchcr.acceso.entities.ResultadoAuditoria;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Registro de decisiones de adopcion.
 */
@Service
public class AuditoriaAdopcionService {

    private final AuditoriaApi auditoria;

    public AuditoriaAdopcionService(AuditoriaApi auditoria) {
        this.auditoria = auditoria;
    }

    /**
     * Registra la decision de una solicitud de adopcion.
     * @param actorId Usuario que realiza la decision.
     * @param solicitudId Identificador de la solicitud.
     * @param aprobada Indica si la solicitud fue aprobada.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrarDecision(UUID actorId, UUID solicitudId, boolean aprobada) {
        String tipoEvento = aprobada ? "ADOPCION_APROBADA" : "ADOPCION_RECHAZADA";
        String resumen = aprobada ? "Solicitud aprobada" : "Solicitud rechazada";

        auditoria.registrarEventoSensible(new EventoAuditoriaRequest(
                actorId,
                TipoActor.USUARIO,
                tipoEvento,
                "SOLICITUD_ADOPCION",
                solicitudId,
                ResultadoAuditoria.EXITO,
                UUID.randomUUID(),
                resumen
        ));
    }
}