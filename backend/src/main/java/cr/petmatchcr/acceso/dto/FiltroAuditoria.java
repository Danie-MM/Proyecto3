package cr.petmatchcr.acceso.dto;

import java.util.UUID;
import java.time.OffsetDateTime;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Filtros para consultar los registros de auditoria.
 */
public record FiltroAuditoria(
    OffsetDateTime fechaInicio,
    OffsetDateTime fechaFin,
    String tipoEvento,
    String recursoTipo,
    UUID recursoId,
    int limite,
    int desplazamiento
) {}
