package cr.petmatchcr.acceso.services;

import cr.petmatchcr.acceso.entities.Usuario;
import cr.petmatchcr.acceso.entities.RolUsuario;
import cr.petmatchcr.acceso.repositories.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.ResponseEntity;
import java.util.Map;
import java.util.UUID;
import java.util.List;
import cr.petmatchcr.acceso.api.AuditoriaApi;
import cr.petmatchcr.acceso.dto.EventoAuditoriaRequest;
import cr.petmatchcr.acceso.entities.TipoActor;
import cr.petmatchcr.acceso.entities.ResultadoAuditoria;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Gestiona las solicitudes de usuarios que desean registrarse como refugio.
 */
@Service
public class SolicitudRefugioService {

    private final UsuarioRepository usuarioRepository;
    private final AuditoriaApi auditoria;

    public SolicitudRefugioService(UsuarioRepository usuarioRepository, AuditoriaApi auditoria) {
        this.usuarioRepository = usuarioRepository;
        this.auditoria = auditoria;
    }

    /**
     * Registra la solicitud de un usuario adoptante.
     * @param email Correo del usuario.
     * @return Estado de la solicitud.
     */
    @Transactional
    public ResponseEntity<?> solicitar(String email) {

        Usuario usuario = usuarioRepository.findOneByEmail(email).orElse(null);

        if (usuario == null || !usuario.isActivo()) {
            return ResponseEntity.status(403).body(Map.of("error", "Usuario no disponible."));
        }

        if (usuario.getRol() != RolUsuario.ADOPTANTE) {
            return ResponseEntity.status(403).body(Map.of("error", "Solo los adoptantes pueden realizar una solicitud."));
        }

        if ("PENDIENTE".equals(usuario.getEstadoSolicitudRefugio())) {
            return ResponseEntity.status(409).body(Map.of("error", "Ya tiene una solicitud pendiente."));
        }

        usuario.setEstadoSolicitudRefugio("PENDIENTE");
        usuarioRepository.save(usuario);
        registrarAuditoria(usuario, usuario, "REFUGIO_SOLICITADO", "Solicitud de refugio registrada.");

        return ResponseEntity.ok(Map.of("estado", "PENDIENTE"));
    }

    /** Registra los cambios de una solicitud en la auditoria. */
    private void registrarAuditoria(Usuario actor, Usuario usuario, String evento, String resumen) {
        EventoAuditoriaRequest datos = new EventoAuditoriaRequest(
                actor.getIdPublico(), TipoActor.USUARIO, evento,
                "USUARIO", usuario.getIdPublico(), ResultadoAuditoria.EXITO,
                UUID.randomUUID(), resumen);

        auditoria.registrarEventoSensible(datos);
    }

    /**
     * Consulta el estado de la solicitud del usuario.
     * @param email Correo del usuario.
     * @return Estado actual de la solicitud.
     */
    @Transactional(readOnly = true)
    public ResponseEntity<?> consultarEstado(String email) {
        Usuario usuario = usuarioRepository.findByEmailAndActivoTrue(email).orElse(null);

        if (usuario == null) {
            return ResponseEntity.status(403).body(Map.of("error", "Usuario no disponible."));
        }

        String estado = usuario.getEstadoSolicitudRefugio();

        if (estado == null) {
            estado = "SIN_SOLICITUD";
        }

        return ResponseEntity.ok(Map.of("estado", estado));
    }

    /** Consulta las solicitudes pendientes de aprobacion. */
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional(readOnly = true)
    public List<Map<String, Object>> listarPendientes() {
        List<Map<String, Object>> solicitudes = new java.util.ArrayList<>();

        for (Usuario usuario : usuarioRepository.findByEstadoSolicitudRefugioAndActivoTrueOrderByNombreCompletoAsc("PENDIENTE")) {
            solicitudes.add(Map.of(
                    "idPublico", usuario.getIdPublico(),
                    "nombreCompleto", usuario.getNombreCompleto(),
                    "email", usuario.getEmail(),
                    "estado", usuario.getEstadoSolicitudRefugio()));
        }

        return solicitudes;
    }

    /**
     * Aprueba o rechaza una solicitud de refugio.
     * @param email Correo del administrador.
     * @param idPublico Identificador del usuario.
     * @param aprobada Indica si se aprueba la solicitud.
     * @return Resultado de la solicitud.
     */
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMINISTRADOR')")
    @Transactional
    public ResponseEntity<?> resolverSolicitud(String email, UUID idPublico, boolean aprobada) {

        Usuario administrador = usuarioRepository.findByEmailAndActivoTrue(email).orElse(null);

        if (administrador == null || administrador.getRol() != RolUsuario.ADMINISTRADOR) {
            return ResponseEntity.status(403).body(Map.of("error", "No tiene permisos."));
        }

        Usuario usuario = usuarioRepository.findOneByIdPublico(idPublico).orElse(null);

        if (usuario == null || !usuario.isActivo()) {
            return ResponseEntity.status(404).body(Map.of("error", "Usuario no disponible."));
        }

        if (usuario.getRol() != RolUsuario.ADOPTANTE || !"PENDIENTE".equals(usuario.getEstadoSolicitudRefugio())) {
            return ResponseEntity.status(409).body(Map.of("error", "No tiene una solicitud pendiente."));
        }

        if (aprobada) {
            usuario.setRol(RolUsuario.REFUGIO);
            usuario.setEstadoSolicitudRefugio("APROBADA");
            usuarioRepository.save(usuario);
            registrarAuditoria(administrador, usuario, "REFUGIO_APROBADO", "Solicitud de refugio aprobada.");
        } else {
            usuario.setEstadoSolicitudRefugio("RECHAZADA");
            usuarioRepository.save(usuario);
            registrarAuditoria(administrador, usuario, "REFUGIO_RECHAZADO", "Solicitud de refugio rechazada.");
        }

        return ResponseEntity.ok(Map.of("estado", usuario.getEstadoSolicitudRefugio()));
    }
}