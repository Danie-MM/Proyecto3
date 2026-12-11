package cr.petmatchcr.mascotas.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class IntentosSolicitudAdopcionRepository {

    private final JdbcTemplate jdbc;

    public record Intento(String huella, UUID solicitudId){}

    public Intento reservar(UUID usuarioId, UUID clave, String huella) {
        jdbc.update("""
                INSERT INTO solicitud_adopcion_intento
                    (usuario_id, solicitud_id, huella)
                    VALUES (?, ?, ?)
                    ON CONFLICT (usuario_id, clave) DO NOTHING
                """, usuarioId, clave, huella);

        return jdbc.queryForObject("""
                SELECT huella, solicitud_id
                FROM solicitud_adopcion_intento
                WHERE usuario_id = ? AND clave = ?
                FOR UPDATE
                """,
                (fila, numero) -> new Intento(
                        fila.getString("huella"),
                        fila.getObject("solicitud_id", UUID.class)
                ),
                usuarioId, clave
        );
    }

    public void completar(UUID usuarioId, UUID clave, UUID solicitudId) {
        jdbc.update("""
                UPDATE solicitud_adopcion_intento
                SET solicitud_id = ?
                WHERE usuario_id = ? AND clave = ?
        """, solicitudId, usuarioId, clave);
    }
}
