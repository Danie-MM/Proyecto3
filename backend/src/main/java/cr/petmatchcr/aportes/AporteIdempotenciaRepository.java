package cr.petmatchcr.aportes;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class AporteIdempotenciaRepository {

    private final JdbcTemplate jdbcTemplate;

    public AporteIdempotenciaRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean reservar(UUID actorId, String clave, String huella) {
        String sql = """
                INSERT INTO aporte_idempotencias
                    (actor_id, clave_idempotencia, huella)
                VALUES (?, ?, ?)
                ON CONFLICT (actor_id, clave_idempotencia)
                DO NOTHING
                """;

        return jdbcTemplate.update(sql, actorId, clave, huella) == 1;
    }

    public Optional<Registro> buscar(UUID actorId, String clave) {
        String sql = """
                SELECT huella, aporte_id
                FROM aporte_idempotencias
                WHERE actor_id = ?
                  AND clave_idempotencia = ?
                """;

        List<Registro> registros = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new Registro(
                        rs.getString("huella").trim(),
                        rs.getObject("aporte_id", UUID.class)
                ),
                actorId,
                clave
        );

        return registros.stream().findFirst();
    }

    public void asociarAporte(
            UUID actorId,
            String clave,
            String huella,
            UUID aporteId) {

        String sql = """
                UPDATE aporte_idempotencias
                SET aporte_id = ?
                WHERE actor_id = ?
                  AND clave_idempotencia = ?
                  AND huella = ?
                  AND aporte_id IS NULL
                """;

        int actualizados = jdbcTemplate.update(
                sql, aporteId, actorId, clave, huella
        );

        if (actualizados != 1) {
            throw new IllegalStateException(
                    "No se pudo asociar el aporte con su clave de idempotencia."
            );
        }
    }

    public record Registro(String huella, UUID aporteId) {
    }
}