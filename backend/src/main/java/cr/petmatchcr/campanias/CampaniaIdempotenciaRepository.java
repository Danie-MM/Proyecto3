
package cr.petmatchcr.campanias;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class CampaniaIdempotenciaRepository {

    private final JdbcTemplate jdbcTemplate;

    public CampaniaIdempotenciaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Reserva una clave de idempotencia.
     *
     * Devuelve true si la clave se reservó por primera vez.
     * Devuelve false si ya existe para ese actor.
     */
    public boolean reservar(UUID actorId, String clave, String huella) {
        String sql = """
                INSERT INTO campania_idempotencias (
                    actor_id,
                    clave_idempotencia,
                    huella
                )
                VALUES (?, ?, ?)
                ON CONFLICT (actor_id, clave_idempotencia) DO NOTHING
                """;

        return jdbcTemplate.update(sql, actorId, clave, huella) == 1;
    }

    /**
     * Busca una operación previamente registrada.
     */
    public Optional<Registro> buscar(UUID actorId, String clave) {
        String sql = """
                SELECT huella, campania_id
                FROM campania_idempotencias
                WHERE actor_id = ?
                  AND clave_idempotencia = ?
                """;

        List<Registro> resultados = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new Registro(
                        rs.getString("huella").trim(),
                        rs.getObject("campania_id", UUID.class)
                ),
                actorId,
                clave
        );

        return resultados.stream().findFirst();
    }

    /**
     * Asocia la clave reservada con la campaña creada.
     */
    public void asociarCampania(
            UUID actorId,
            String clave,
            String huella,
            UUID campaniaId
    ) {
        String sql = """
                UPDATE campania_idempotencias
                SET campania_id = ?
                WHERE actor_id = ?
                  AND clave_idempotencia = ?
                  AND huella = ?
                  AND campania_id IS NULL
                """;

        int actualizadas = jdbcTemplate.update(
                sql,
                campaniaId,
                actorId,
                clave,
                huella
        );

        if (actualizadas != 1) {
            throw new IllegalStateException(
                    "No se pudo asociar la clave de idempotencia con la campaña."
            );
        }
    }

    public record Registro(String huella, UUID campaniaId) {
    }
}
