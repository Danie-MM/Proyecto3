
package cr.petmatchcr.extravios.repository;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Gestiona la persistencia de los trabajos de avisos
 * asociados a los reportes de extravío.
 */
@Repository
@RequiredArgsConstructor
public class TrabajoAvisoRepository {

    private final JdbcTemplate jdbc;

    /**
     * Registra un trabajo pendiente de avisos por proximidad.
     * Cada reporte puede tener un único trabajo asociado.
     *
     * @param reporteId identificador del reporte de extravío
     */
    public void registrarPendiente(UUID reporteId) {

        jdbc.update("""
                INSERT INTO reporte_extravio_trabajo_aviso (
                    reporte_id,
                    estado
                )
                VALUES (?, 'PENDIENTE')
                ON CONFLICT (reporte_id) DO NOTHING
                """,
                reporteId
        );
    }

    /**
     * Cancela el trabajo pendiente asociado a un reporte
     * de extravío que ha sido cerrado.
     *
     * Conserva el historial y los intentos registrados.
     *
     * @param reporteId identificador del reporte de extravío
     */
    public void cancelarPendiente(UUID reporteId) {

        jdbc.update("""
                UPDATE reporte_extravio_trabajo_aviso
                SET estado = 'CANCELADO',
                    actualizado_en = CURRENT_TIMESTAMP
                WHERE reporte_id = ?
                  AND estado = 'PENDIENTE'
                """,
                reporteId
        );
    }
}
