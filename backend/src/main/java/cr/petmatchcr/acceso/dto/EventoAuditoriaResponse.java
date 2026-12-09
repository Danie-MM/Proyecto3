package cr.petmatchcr.acceso.dto;

import java.util.UUID;
import java.time.OffsetDateTime;
import cr.petmatchcr.acceso.entities.TipoActor;
import cr.petmatchcr.acceso.entities.ResultadoAuditoria;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Informacion de un evento registrado en auditoria.
 */
public record EventoAuditoriaResponse(
    UUID id,
    OffsetDateTime creadoEn,
    UUID actorUsuarioId,
    TipoActor tipoActor,
    String tipoEvento,
    String recursoTipo,
    UUID recursoId,
    ResultadoAuditoria resultado,
    UUID trazaId,
    String resumenSeguro
) {}
