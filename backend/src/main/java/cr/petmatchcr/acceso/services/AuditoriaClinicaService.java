package cr.petmatchcr.acceso.services;

import java.util.UUID;
import cr.petmatchcr.acceso.api.AuditoriaApi;
import cr.petmatchcr.acceso.dto.EventoAuditoriaRequest;
import cr.petmatchcr.acceso.entities.TipoActor;
import cr.petmatchcr.acceso.entities.ResultadoAuditoria;
import cr.petmatchcr.mascotas.clinica.AccesoClinico;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Registro de auditoria de permisos clinicos.
 */
@Service
public class AuditoriaClinicaService {

    private final AuditoriaApi auditoria;

    public AuditoriaClinicaService(AuditoriaApi auditoria) {
        this.auditoria = auditoria;
    }

    /**
     * Registra un cambio de permiso clinico.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void auditarPermiso(AccesoClinico.Accion accion, UUID actorId, UUID permisoId, UUID mascotaId) {
        EventoAuditoriaRequest evento = new EventoAuditoriaRequest(
                actorId,
                TipoActor.USUARIO,
                accion.name(),
                "PERMISO_CLINICO",
                permisoId,
                ResultadoAuditoria.EXITO,
                UUID.randomUUID(),
                "Mascota: " + mascotaId
        );
        auditoria.registrarEventoSensible(evento);
    }
}