package cr.petmatchcr.aportes;

import java.time.OffsetDateTime;
import java.util.UUID;

public record AporteResumenRespuesta(
        UUID id,
        UUID referenciaOperacion,
        UUID organizacionId,
        UUID campaniaId,
        UUID donanteId,
        String monto,
        String moneda,
        String estado,
        String modo,
        OffsetDateTime creadoEn,
        OffsetDateTime confirmadoEn
) {}