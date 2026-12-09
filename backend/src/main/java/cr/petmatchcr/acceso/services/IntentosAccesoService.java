
package cr.petmatchcr.security;

import cr.petmatchcr.acceso.api.AuditoriaApi;
import cr.petmatchcr.acceso.dto.EventoAuditoriaRequest;
import cr.petmatchcr.acceso.entities.TipoActor;
import cr.petmatchcr.acceso.entities.ResultadoAuditoria;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;

/**
 * Versión 01
 * Autora: Daniela Morales
 *
 * Descripción: Servicio encargado de controlar los intentos
 * fallidos de inicio de sesión y bloquear temporalmente el acceso.
 */
@Service
public class IntentosAccesoService {

    private static final int MAX_INTENTOS = 5;
    private static final long TIEMPO_BLOQUEO = 15 * 60;

    private final JdbcTemplate jdbc;
    private final AuditoriaApi auditoria;

    public IntentosAccesoService(JdbcTemplate jdbc, AuditoriaApi auditoria) {
        this.auditoria = auditoria;
        this.jdbc = jdbc;
    }

    /**
     * Comprueba si una dirección IP tiene el acceso bloqueado.
     */
    public boolean bloqueado(String origen) {

        String sql = """
                SELECT bloqueado_hasta
                FROM intentos_acceso
                WHERE origen = ?
                """;

        return Boolean.TRUE.equals(jdbc.query(sql, rs -> {
            if (rs.next()) {
                Timestamp fechaBloqueo = rs.getTimestamp("bloqueado_hasta");

                return fechaBloqueo != null
                        && fechaBloqueo.toInstant().isAfter(Instant.now());
            }

            return false;
        }, origen));
    }

    /**
     * Registra un intento fallido y bloquea el acceso
     * cuando se llega a cinco intentos en quince minutos.
     */
    @Transactional
    public void fallo(String origen) {

        Instant ahora = Instant.now();
        Instant inicioVentana = ahora.minusSeconds(TIEMPO_BLOQUEO);
        Instant finBloqueo = ahora.plusSeconds(TIEMPO_BLOQUEO);

        String sql = """
                INSERT INTO intentos_acceso
                    (origen, intentos, inicio_ventana, bloqueado_hasta)
                VALUES (?, 1, ?, NULL)
                ON CONFLICT (origen) DO UPDATE SET
                    intentos = CASE
                        WHEN intentos_acceso.inicio_ventana <= ? THEN 1
                        ELSE intentos_acceso.intentos + 1
                    END,
                    inicio_ventana = CASE
                        WHEN intentos_acceso.inicio_ventana <= ? THEN ?
                        ELSE intentos_acceso.inicio_ventana
                    END,
                    bloqueado_hasta = CASE
                        WHEN intentos_acceso.inicio_ventana > ?
                             AND intentos_acceso.intentos + 1 >= ?
                        THEN CAST(? AS TIMESTAMPTZ)
                        ELSE NULL
                    END
                WHERE intentos_acceso.bloqueado_hasta IS NULL
                   OR intentos_acceso.bloqueado_hasta <= CURRENT_TIMESTAMP
                RETURNING intentos
                """;

        Integer cantidad = jdbc.query(sql, rs -> rs.next() ? rs.getInt("intentos") : null,
                origen,
                Timestamp.from(ahora),
                Timestamp.from(inicioVentana),
                Timestamp.from(inicioVentana),
                Timestamp.from(ahora),
                Timestamp.from(inicioVentana),
                MAX_INTENTOS,
                Timestamp.from(finBloqueo));

        UUID trazaId = UUID.randomUUID();
        registrarAuditoria("LOGIN_FALLIDO", "Intento de acceso rechazado.", trazaId);

        if (cantidad != null && cantidad == MAX_INTENTOS) {
            registrarAuditoria("ACCESO_BLOQUEADO", "Acceso bloqueado temporalmente.", trazaId);
        }
    }

    /**
     * Elimina los intentos fallidos después de iniciar sesión.
     */
    public void exito(String origen) {

        String sql = "DELETE FROM intentos_acceso WHERE origen = ?";

        jdbc.update(sql, origen);
    }

    /**
     * Registra los eventos de acceso rechazado.
     * @param tipoEvento Tipo de evento.
     * @param resumen Descripcion del evento.
     * @param trazaId Identificador de la operacion.
     */
    private void registrarAuditoria(String tipoEvento, String resumen, UUID trazaId) {
        EventoAuditoriaRequest evento = new EventoAuditoriaRequest(
                null, TipoActor.ANONIMO, tipoEvento,
                "ACCESO", null, ResultadoAuditoria.RECHAZADO,
                trazaId, resumen);

        auditoria.registrarEventoSensible(evento);
    }
}
