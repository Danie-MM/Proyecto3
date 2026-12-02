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
 * @description Auditoria de pagos, entregas y correcciones clinicas.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class AuditoriaOperacionesService {

    private final AuditoriaApi auditoria;

    public AuditoriaOperacionesService(AuditoriaApi auditoria) {
        this.auditoria = auditoria;
    }

    /** Registra la confirmacion de un pago. */
    public void registrarPago(UUID actorId, UUID pagoId) {
        registrar(actorId, pagoId, "PAGO_CONFIRMADO", "PAGO", "Pago confirmado");
    }

    /** Registra la confirmacion de una entrega. */
    public void registrarEntrega(UUID actorId, UUID entregaId) {
        registrar(actorId, entregaId, "ENTREGA_CONFIRMADA", "ENTREGA", "Entrega confirmada");
    }

    /** Registra una correccion del expediente clinico. */
    public void registrarCorreccionClinica(UUID actorId, UUID eventoId) {
        registrar(actorId, eventoId, "CORRECCION_CLINICA", "EVENTO_VETERINARIO", "Registro clinico corregido");
    }

    private void registrar(UUID actorId, UUID recursoId, String evento, String recurso, String resumen) {
        auditoria.registrarEventoSensible(new EventoAuditoriaRequest(
                actorId, TipoActor.USUARIO, evento, recurso, recursoId,
                ResultadoAuditoria.EXITO, UUID.randomUUID(), resumen));
    }
}