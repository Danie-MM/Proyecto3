package cr.petmatchcr.aportes;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AporteDetalleRespuesta(
        UUID id,
        UUID referenciaOperacion,
        UUID organizacionId,
        UUID campaniaId,
        UUID donanteId,
        String monto,
        String moneda,
        String estado,
        String modo,
        Boolean conciliacionPendiente,
        String mensaje,
        OffsetDateTime creadoEn,
        OffsetDateTime confirmadoEn,
        Long version
) {}