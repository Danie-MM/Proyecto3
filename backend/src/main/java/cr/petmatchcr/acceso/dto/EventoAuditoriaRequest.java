package cr.petmatchcr.acceso.dto;

import java.util.UUID;
import cr.petmatchcr.acceso.entities.TipoActor;
import cr.petmatchcr.acceso.entities.ResultadoAuditoria;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Datos necesarios para registrar un evento de auditoria.
 */
public record EventoAuditoriaRequest(
    UUID actorUsuarioId,
    TipoActor tipoActor,
    String tipoEvento,
    String recursoTipo,
    UUID recursoId,
    ResultadoAuditoria resultado,
    UUID trazaId,
    String resumenSeguro
) {}
