package cr.petmatchcr.mascotas.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Decisión comunicable; los permisos, el actor y la fecha los fija el servidor. */
public record DecisionSolicitudAdopcionDTO(
        @NotNull @PositiveOrZero Integer versionEsperada,
        @NotNull @Pattern(regexp = "APROBADA|RECHAZADA") String estado,
        @Size(max = 1000) String motivo) {}
