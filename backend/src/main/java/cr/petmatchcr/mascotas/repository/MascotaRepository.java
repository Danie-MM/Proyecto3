package cr.petmatchcr.mascotas.repository;

import cr.petmatchcr.mascotas.dto.CrearMascotaSolicitud;
import cr.petmatchcr.mascotas.dto.EditarMascotaSolicitud;
import cr.petmatchcr.mascotas.dto.DesactivarMascotaSolicitud;
import cr.petmatchcr.mascotas.model.Comportamiento;
import cr.petmatchcr.mascotas.model.Especie;
import cr.petmatchcr.mascotas.model.Mascota;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;

import org.springframework.dao.DataRetrievalFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Guarda y consulta mascotas en PostgreSQL.
 */
@Repository
public class MascotaRepository {

    private final JdbcTemplate jdbc;

    /**
     * Recibe la herramienta utilizada para ejecutar SQL.
     */
    public MascotaRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Consulta y bloquea la organización de una mascota disponible
     * mientras se procesa una solicitud de adopción.
     */
    public Optional<UUID> buscarOrganizacionParaAdopcion(UUID mascotaId) {
        String sql = """
                SELECT organizacion_id
                FROM mascota
                WHERE id = ?
                  AND activa = true
                  AND disponibilidad = 'DISPONIBLE'
                  AND organizacion_id IS NOT NULL
                FOR UPDATE
                """;

        return jdbc.query(
                sql,
                (fila, indice) ->
                        fila.getObject("organizacion_id", UUID.class),
                mascotaId
        ).stream().findFirst();
    }

    /**
     * Conserva el alta individual original y guarda también
     * la dirección de la foto y la descripción.
     */
    @Transactional
    public UUID crearIndividual(
            UUID responsableId,
            CrearMascotaSolicitud solicitud) {

        UUID id = jdbc.queryForObject(
                "CALL create_mascota_pr(?, ?, ?, ?, ?, ?, ?, NULL)",
                UUID.class,
                responsableId,
                solicitud.nombre(),
                solicitud.especie(),
                solicitud.edadEstimadaMeses(),
                solicitud.tamano(),
                solicitud.energia(),
                arreglo(solicitud.comportamientoIds())
        );

        jdbc.update("""
                UPDATE mascota
                SET foto_url = ?, descripcion = COALESCE(?, '')
                WHERE id = ?
                """,
                solicitud.fotoUrl(),
                solicitud.descripcion(),
                id
        );

        return id;
    }

    /**
     * Crea una mascota usando permisos y una clave de idempotencia.
     * Requiere un procedimiento que reciba foto y descripción.
     */
    @Transactional
    public Mascota crear(
            UUID actorId,
            Set<UUID> organizaciones,
            UUID clave,
            CrearMascotaSolicitud solicitud) {

        UUID id = jdbc.queryForObject(
                """
                CALL create_mascota_privada_pr(
                    ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NULL
                )
                """,
                UUID.class,
                actorId,
                arreglo(organizaciones),
                clave,
                solicitud.nombre(),
                solicitud.especie(),
                solicitud.edadEstimadaMeses(),
                solicitud.tamano(),
                solicitud.energia(),
                arreglo(solicitud.comportamientoIds()),
                solicitud.organizacionId(),
                solicitud.fotoUrl(),
                solicitud.descripcion()
        );

        return resultado(id, actorId, organizaciones);
    }

    /**
     * Consulta una mascota si el actor tiene acceso a ella.
     */
    public Optional<Mascota> consultar(
            UUID id,
            UUID actorId,
            Set<UUID> organizaciones) {

        String sql = """
                SELECT p.*, m.foto_url, m.descripcion,
                       EXISTS (
                           SELECT 1
                           FROM archivo_mascota a
                           WHERE a.mascota_id = p.id
                             AND a.activa
                       ) AS tiene_foto
                FROM ret_id_mascota_autorizada_pr(?, ?, ?) p
                JOIN mascota m ON m.id = p.id
                """;

        return jdbc.query(
                sql,
                this::mapear,
                id,
                actorId,
                arreglo(organizaciones)
        ).stream().findFirst();
    }

    /**
     * Lista las mascotas autorizadas con filtros y paginación.
     */
    public List<Mascota> listar(
            UUID actorId,
            Set<UUID> organizaciones,
            UUID organizacionId,
            Boolean activas,
            int pagina,
            int limite) {

        String sql = """
                SELECT p.*, m.foto_url, m.descripcion,
                       EXISTS (
                           SELECT 1
                           FROM archivo_mascota a
                           WHERE a.mascota_id = p.id
                             AND a.activa
                       ) AS tiene_foto
                FROM ret_all_mascota_pr(?, ?, ?, ?, ?, ?) p
                JOIN mascota m ON m.id = p.id
                ORDER BY p.creado_en DESC, p.id
                """;

        return jdbc.query(
                sql,
                this::mapear,
                actorId,
                arreglo(organizaciones),
                organizacionId,
                activas,
                pagina,
                limite
        );
    }

    /**
     * Cuenta las mascotas que cumplen los filtros y permisos.
     */
    public long contar(
            UUID actorId,
            Set<UUID> organizaciones,
            UUID organizacionId,
            Boolean activas) {

        Long total = jdbc.queryForObject(
                "SELECT count_mascota_pr(?, ?, ?, ?)",
                Long.class,
                actorId,
                arreglo(organizaciones),
                organizacionId,
                activas
        );

        return total == null ? 0 : total;
    }

    /**
     * Edita el perfil y la descripción comprobando la versión.
     * La foto conserva su flujo independiente.
     */
    @Transactional
    public Mascota editar(
            UUID id,
            UUID actorId,
            Set<UUID> organizaciones,
            EditarMascotaSolicitud solicitud) {

        UUID actualizado = jdbc.queryForObject(
                """
                CALL update_mascota_privada_pr(
                    ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NULL
                )
                """,
                UUID.class,
                id,
                actorId,
                arreglo(organizaciones),
                solicitud.nombre(),
                solicitud.especie(),
                solicitud.edadEstimadaMeses(),
                solicitud.tamano(),
                solicitud.energia(),
                arreglo(solicitud.comportamientoIds()),
                solicitud.versionEsperada(),
                solicitud.descripcion()
        );

        return resultado(actualizado, actorId, organizaciones);
    }

    /**
     * Desactiva una mascota comprobando permisos y versión.
     */
    @Transactional
    public Mascota desactivar(
            UUID id,
            UUID actorId,
            Set<UUID> organizaciones,
            UUID clave,
            DesactivarMascotaSolicitud solicitud) {

        UUID actualizado = jdbc.queryForObject(
                "CALL deactivate_mascota_pr(?, ?, ?, ?, ?, ?, NULL)",
                UUID.class,
                id,
                actorId,
                arreglo(organizaciones),
                clave,
                solicitud.motivo(),
                solicitud.versionEsperada()
        );

        return resultado(actualizado, actorId, organizaciones);
    }

    /**
     * Recupera el perfil después de una operación.
     */
    private Mascota resultado(
            UUID id,
            UUID actorId,
            Set<UUID> organizaciones) {

        return consultar(id, actorId, organizaciones)
                .orElseThrow(() -> new DataRetrievalFailureException(
                        "La operación no devolvió un perfil accesible."
                ));
    }

    /**
     * Convierte identificadores Java en un arreglo SQL de UUID.
     */
    private SqlArrayValue arreglo(Collection<UUID> valores) {
        return new SqlArrayValue("uuid", valores.toArray());
    }

    /**
     * Convierte una fila SQL en una mascota con sus etiquetas,
     * descripción y datos de foto.
     */
    private Mascota mapear(ResultSet fila, int indice) throws SQLException {
        Especie especie = new Especie(
                fila.getObject("especie_id", UUID.class),
                fila.getString("especie"),
                fila.getString("especie_nombre"),
                fila.getBoolean("especie_activa")
        );

        Object[] ids =
                (Object[]) fila.getArray("comportamiento_ids").getArray();
        Object[] nombres =
                (Object[]) fila.getArray("comportamiento_nombres").getArray();
        Object[] activas =
                (Object[]) fila.getArray("comportamiento_activas").getArray();

        List<Comportamiento> etiquetas = new ArrayList<>();

        for (int i = 0; i < ids.length; i++) {
            etiquetas.add(new Comportamiento(
                    (UUID) ids[i],
                    (String) nombres[i],
                    (Boolean) activas[i]
            ));
        }

        Mascota mascota = new Mascota(
                fila.getObject("id", UUID.class),
                fila.getTimestamp("creado_en").toInstant(),
                fila.getInt("version"),
                fila.getString("nombre"),
                especie,
                fila.getInt("edad_estimada_meses"),
                fila.getString("tamano"),
                fila.getString("energia"),
                fila.getObject("responsable_usuario_id", UUID.class),
                fila.getObject("organizacion_id", UUID.class),
                fila.getString("disponibilidad"),
                fila.getBoolean("activa"),
                etiquetas,
                fila.getBoolean("tiene_foto"),
                fila.getString("descripcion")
        );

        mascota.setFotoUrl(fila.getString("foto_url"));

        return mascota;
    }
}