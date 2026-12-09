package cr.petmatchcr.acceso.dto;

import jakarta.validation.constraints.*;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Datos para iniciar sesion con correo y contrasena.
 */
public record LoginLocalRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 72) String contrasena
) {}