package cr.petmatchcr.mascotas.repository;

import cr.petmatchcr.mascotas.service.ErrorMascota;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Bloqueos compartidos con A y B para decidir con permisos y disponibilidad vigentes. */
@Repository
public class RevisionSolicitudAdopcionRepository {
    private final JdbcTemplate jdbc;

    public RevisionSolicitudAdopcionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Referencia(UUID mascotaId, UUID organizacionId) {}

    /** Lee referencias sin cargar una entidad JPA que pudiera quedar desactualizada. */
    public Referencia referencia(UUID solicitudId) {
        return jdbc.query("""
                SELECT mascota_id, organizacion_id FROM solicitud_adopcion
                WHERE solicitud_adopcion_id = ?
                """, (fila, indice) -> new Referencia(
                fila.getObject("mascota_id", UUID.class),
                fila.getObject("organizacion_id", UUID.class)), solicitudId)
                .stream().findFirst().orElseThrow(RevisionSolicitudAdopcionRepository::ausente);
    }

    /** Mantiene el permiso vigente hasta confirmar la decisión; una revocación espera. */
    public void bloquearPermiso(UUID actorId, UUID organizacionId) {
        var organizaciones = jdbc.queryForList("""
                SELECT id FROM organizaciones WHERE id = ? AND activa FOR SHARE
                """, UUID.class, organizacionId);
        if (organizaciones.isEmpty()) throw ausente();

        var permisos = jdbc.queryForList("""
                SELECT m.id FROM organizacion_miembros m
                JOIN usuarios u ON u.id = m.usuario_id
                WHERE m.organizacion_id = ? AND u.id_publico = ?
                  AND m.activo AND m.puede_administrar AND u.activo
                FOR SHARE OF m, u
                """, Long.class, organizacionId, actorId);
        if (permisos.isEmpty()) throw ausente();
    }

    /** Comparte el bloqueo del perfil con los cambios de disponibilidad de B. */
    public void bloquearMascotaDisponible(Referencia referencia) {
        var disponible = jdbc.query("""
                SELECT activa, disponibilidad, organizacion_id
                FROM mascota WHERE id = ? FOR UPDATE
                """, (fila, indice) -> fila.getBoolean("activa")
                && "DISPONIBLE".equals(fila.getString("disponibilidad"))
                && referencia.organizacionId().equals(
                        fila.getObject("organizacion_id", UUID.class)), referencia.mascotaId());
        if (disponible.isEmpty() || !disponible.getFirst()) {
            throw new ErrorMascota(409, "DISPONIBILIDAD_MODIFICADA",
                    "La mascota cambió de disponibilidad u organización. Actualizá los datos.");
        }
    }

    public static ErrorMascota ausente() {
        return new ErrorMascota(404, "NO_ENCONTRADA", "La solicitud no existe o no está disponible para tu cuenta.");
    }
}
