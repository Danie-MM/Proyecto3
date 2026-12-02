package cr.petmatchcr.acceso.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Datos para registrar una cuenta sin Google.
 */
public record RegistroLocalRequest(
        @NotBlank @Size(max = 150) String nombreCompleto,
        @NotNull @PastOrPresent LocalDate fechaNacimiento,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String contrasena
) {}