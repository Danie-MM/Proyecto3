package cr.petmatchcr.acceso.repositories;

import java.util.List;
import java.util.UUID;
import java.time.OffsetDateTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import cr.petmatchcr.acceso.dto.EventoAuditoriaRequest;
import cr.petmatchcr.acceso.dto.EventoAuditoriaResponse;
import cr.petmatchcr.acceso.dto.FiltroAuditoria;
import cr.petmatchcr.acceso.entities.TipoActor;
import cr.petmatchcr.acceso.entities.ResultadoAuditoria;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Registro y consulta de eventos de auditoria.
 */
@Repository
public class AuditoriaRepository {

    private final JdbcTemplate jdbc;

    public AuditoriaRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Registra un evento en la base de datos.
     * @param evento Datos del evento.
     */
    public void registrar(EventoAuditoriaRequest evento) {
        String sql = "CALL registrar_evento_auditoria(CAST(? AS UUID), CAST(? AS VARCHAR), CAST(? AS VARCHAR), CAST(? AS VARCHAR), CAST(? AS UUID), CAST(? AS VARCHAR), CAST(? AS UUID), CAST(? AS VARCHAR))";

        jdbc.update(sql,
            evento.actorUsuarioId(),
            evento.tipoActor().name(),
            evento.tipoEvento(),
            evento.recursoTipo(),
            evento.recursoId(),
            evento.resultado().name(),
            evento.trazaId(),
            evento.resumenSeguro()
        );
    }

    /**
     * Consulta los eventos registrados.
     * @param filtro Filtros de busqueda.
     * @return Lista de eventos.
     */
    public List<EventoAuditoriaResponse> consultar(FiltroAuditoria filtro) {
        String sql = "SELECT * FROM consultar_eventos_auditoria("
            + "CAST(? AS TIMESTAMPTZ), CAST(? AS TIMESTAMPTZ), "
            + "CAST(? AS VARCHAR), CAST(? AS VARCHAR), CAST(? AS UUID), ?, ?)";

        return jdbc.query(sql, (rs, fila) -> new EventoAuditoriaResponse(
            rs.getObject("id", UUID.class),
            rs.getObject("creado_en", OffsetDateTime.class),
            rs.getObject("actor_usuario_id", UUID.class),
            TipoActor.valueOf(rs.getString("tipo_actor")),
            rs.getString("tipo_evento"),
            rs.getString("recurso_tipo"),
            rs.getObject("recurso_id", UUID.class),
            ResultadoAuditoria.valueOf(rs.getString("resultado")),
            rs.getObject("traza_id", UUID.class),
            rs.getString("resumen_seguro")
        ),
            filtro.fechaInicio(),
            filtro.fechaFin(),
            filtro.tipoEvento(),
            filtro.recursoTipo(),
            filtro.recursoId(),
            filtro.limite(),
            filtro.desplazamiento()
        );
    }
}
