package cr.petmatchcr.mascotas.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/** Versión de la solicitud que el representante acaba de consultar. */
public record RevisionSolicitudAdopcionDTO(
        @NotNull @PositiveOrZero Integer versionEsperada) {}
