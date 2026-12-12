package cr.petmatchcr.mascotas.service;

import cr.petmatchcr.acceso.services.AuditoriaAdopcionService;
import cr.petmatchcr.mascotas.model.*;
import cr.petmatchcr.mascotas.repository.RevisionSolicitudAdopcionRepository;
import cr.petmatchcr.mascotas.repository.SolicitudAdopcionRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Revisión y decisión de solicitudes dentro del ámbito actual del representante. */
@Service
public class RevisionSolicitudAdopcionService {
    private final SolicitudAdopcionRepository solicitudes;
    private final RevisionSolicitudAdopcionRepository bloqueos;
    private final ContextoMascotas contexto;
    private final EventoSolicitudAdopcionService eventos;
    private final AuditoriaAdopcionService auditoria;

    public RevisionSolicitudAdopcionService(SolicitudAdopcionRepository solicitudes,
            RevisionSolicitudAdopcionRepository bloqueos, ContextoMascotas contexto,
            EventoSolicitudAdopcionService eventos, AuditoriaAdopcionService auditoria) {
        this.solicitudes = solicitudes;
        this.bloqueos = bloqueos;
        this.contexto = contexto;
        this.eventos = eventos;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public List<SolicitudAdopcion> listar(UUID organizacionId) {
        exigirAmbito(contexto.actual(), organizacionId);
        return solicitudes.findByOrganizacionIdOrderBySolicitudAdopcionIdAsc(organizacionId);
    }

    @Transactional
    public SolicitudAdopcion revisar(UUID id, Integer versionEsperada) {
        return transicionar(id, versionEsperada, EstadoSolicitudAdopcion.EN_REVISION, null);
    }

    @Transactional
    public SolicitudAdopcion decidir(UUID id, Integer versionEsperada, String estado, String motivo) {
        if (!"APROBADA".equals(estado) && !"RECHAZADA".equals(estado)) {
            throw new ErrorMascota(400, "VALIDACION", "Elegí APROBADA o RECHAZADA.");
        }
        String texto = motivo == null ? null : motivo.strip();
        if (("RECHAZADA".equals(estado) && (texto == null || texto.isEmpty()))
                || (texto != null && texto.length() > 1000)) {
            throw new ErrorMascota(400, "VALIDACION",
                    "El rechazo requiere un motivo comunicable de hasta 1000 caracteres.");
        }
        return transicionar(id, versionEsperada, EstadoSolicitudAdopcion.valueOf(estado), texto);
    }

    /** Bloquea permiso, mascota y solicitud; estado y evento se confirman juntos. */
    private SolicitudAdopcion transicionar(UUID id, Integer versionEsperada,
            EstadoSolicitudAdopcion destino, String motivo) {
        if (versionEsperada == null || versionEsperada < 0) {
            throw new ErrorMascota(400, "VALIDACION", "Indicá una versión válida.");
        }
        var actor = contexto.actual();
        var referencia = bloqueos.referencia(id);
        exigirAmbito(actor, referencia.organizacionId());
        bloqueos.bloquearPermiso(actor.usuarioId(), referencia.organizacionId());
        bloqueos.bloquearMascotaDisponible(referencia);
        var solicitud = solicitudes.bloquearPorId(id)
                .orElseThrow(RevisionSolicitudAdopcionRepository::ausente);

        if (solicitud.getVersion() != versionEsperada) {
            throw new ErrorMascota(409, "VERSION_DESACTUALIZADA",
                    "La solicitud cambió. Actualizá el detalle antes de decidir.");
        }
        String origen = solicitud.getEstado();
        String esperado = destino == EstadoSolicitudAdopcion.EN_REVISION ? "ENVIADA" : "EN_REVISION";
        if (!esperado.equals(origen)) {
            throw new ErrorMascota(409, "TRANSICION_NO_PERMITIDA",
                    "El estado actual no permite esta operación. Actualizá el detalle.");
        }

        int versionAnterior = solicitud.getVersion();
        solicitud.setEstado(destino.name());
        if (destino != EstadoSolicitudAdopcion.EN_REVISION) {
            solicitud.setUltimoDecisorUsuarioId(actor.usuarioId());
            solicitud.setMotivoUltimaDecision(motivo);
        }
        solicitudes.saveAndFlush(solicitud);
        registrarEvento(solicitud, origen, destino, motivo, versionAnterior);
        if (destino != EstadoSolicitudAdopcion.EN_REVISION) {
            auditoria.registrarDecision(actor.usuarioId(), id, destino == EstadoSolicitudAdopcion.APROBADA);
        }
        return solicitud;
    }

    private void exigirAmbito(ContextoMascotas.Actor actor, UUID organizacionId) {
        if (!actor.organizaciones().contains(organizacionId)) {
            throw RevisionSolicitudAdopcionRepository.ausente();
        }
    }

    private void registrarEvento(SolicitudAdopcion solicitud, String origen,
            EstadoSolicitudAdopcion destino, String motivo, int versionAnterior) {
        var evento = new EventoSolicitudAdopcion();
        evento.setSolicitudAdopcionId(solicitud.getSolicitudAdopcionId());
        evento.setAccion(switch (destino) {
            case EN_REVISION -> AccionSolicitudAdopcion.INICIO_REVISION;
            case APROBADA -> AccionSolicitudAdopcion.APROBACION;
            default -> AccionSolicitudAdopcion.RECHAZO;
        });
        evento.setEstadoAnterior(EstadoSolicitudAdopcion.valueOf(origen));
        evento.setEstadoNuevo(destino);
        evento.setMotivo(motivo);
        evento.setVersionAnterior(versionAnterior);
        evento.setVersionNueva(solicitud.getVersion());
        eventos.registrar(evento);
    }
}
