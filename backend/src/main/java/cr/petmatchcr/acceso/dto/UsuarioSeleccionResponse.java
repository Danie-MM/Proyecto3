package cr.petmatchcr.acceso.dto;

import java.util.UUID;

/**
 * Versión 01
 * Autora: Daniela Morales
 *
 * Descripción: Datos del usuario para la selección
 * de miembros de una organización.
 */
public record UsuarioSeleccionResponse(
        UUID usuarioId,
        String nombreCompleto
 ) {
}

