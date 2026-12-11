
package cr.petmatchcr.acceso.services;

import cr.petmatchcr.mascotas.api.AmbitosMascotas;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Versión 01
 * Autora: Daniela Morales
 *
 * Descripción: Permite consultar las organizaciones
 * y los permisos del usuario.
 */
@Service
@Profile("!demo-b01")
public class AmbitosMascotasPersistentes implements AmbitosMascotas {

    private final JdbcTemplate jdbc;

    public AmbitosMascotasPersistentes(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Set<UUID> organizacionesAdministrables(UUID usuarioId) {
        String sql = """
                SELECT o.id
                FROM organizaciones o
                JOIN organizacion_miembros m ON m.organizacion_id = o.id
                JOIN usuarios u ON u.id = m.usuario_id
                WHERE u.id_publico = ?
                AND u.activo = TRUE
                AND o.activa = TRUE
                AND m.activo = TRUE
                AND m.puede_administrar = TRUE
                """;

        var organizaciones = jdbc.queryForList(sql, UUID.class, usuarioId);

        return Set.copyOf(organizaciones);
    }

    /**
     * Consulta el nombre de una organización actualmente activa.
     * Permite integrar las validaciones de publicación y catálogo
     * del módulo de mascotas con las organizaciones persistentes.
     *
     * @param organizacionId identificador de la organización
     * @return nombre de la organización activa, si existe
     */
    @Override
    public Optional<String> nombreOrganizacionActiva(UUID organizacionId) {
        if (organizacionId == null) {
            return Optional.empty();
        }

        String sql = """
                SELECT nombre
                FROM organizaciones
                WHERE id = ?
                AND activa = TRUE
                """;

        return jdbc.queryForList(sql, String.class, organizacionId)
                .stream()
                .findFirst();
    }

    @Override
    public String nombreOrganizacion(UUID organizacionId) {
        return nombreOrganizacionActiva(organizacionId)
                .orElseGet(() -> "Organización " + organizacionId);
    }
}
