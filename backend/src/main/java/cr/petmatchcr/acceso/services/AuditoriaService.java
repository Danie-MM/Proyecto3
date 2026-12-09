package cr.petmatchcr.acceso.services;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import cr.petmatchcr.acceso.api.AuditoriaApi;
import cr.petmatchcr.acceso.dto.EventoAuditoriaRequest;
import cr.petmatchcr.acceso.dto.EventoAuditoriaResponse;
import cr.petmatchcr.acceso.dto.FiltroAuditoria;
import cr.petmatchcr.acceso.entities.TipoActor;
import cr.petmatchcr.acceso.repositories.AuditoriaRepository;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Servicio para el registro y consulta de auditoria.
 */
@Service
public class AuditoriaService implements AuditoriaApi {

    private final AuditoriaRepository repositorio;

    public AuditoriaService(AuditoriaRepository repositorio) {
        this.repositorio = repositorio;
    }

    /**
     * Registra una operacion sensible.
     * @param evento Datos de la operacion.
     */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrarEventoSensible(EventoAuditoriaRequest evento) {

        if (evento == null || evento.tipoActor() == null
                || evento.resultado() == null || evento.trazaId() == null) {
            throw new IllegalArgumentException("Datos de auditoria incompletos.");
        }

        if (evento.tipoEvento() == null
                || !evento.tipoEvento().matches("[A-Z0-9_]{1,80}")) {
            throw new IllegalArgumentException("Tipo de evento invalido.");
        }

        if (evento.recursoTipo() == null
                || !evento.recursoTipo().matches("[A-Z0-9_]{1,80}")) {
            throw new IllegalArgumentException("Tipo de recurso invalido.");
        }

        if (evento.tipoActor() == TipoActor.USUARIO
                && evento.actorUsuarioId() == null) {
            throw new IllegalArgumentException("Se requiere el usuario.");
        }

        if (evento.tipoActor() != TipoActor.USUARIO
                && evento.actorUsuarioId() != null) {
            throw new IllegalArgumentException("El tipo de actor no corresponde.");
        }

        if (evento.resumenSeguro() != null
                && evento.resumenSeguro().length() > 500) {
            throw new IllegalArgumentException("El resumen es demasiado largo.");
        }

        repositorio.registrar(evento);
    }

    /**
     * Consulta los eventos segun los filtros.
     * @param filtro Datos de busqueda.
     * @return Eventos encontrados.
     */
    @Transactional(readOnly = true)
    public List<EventoAuditoriaResponse> consultar(FiltroAuditoria filtro) {

        if (filtro == null) {
            throw new IllegalArgumentException("Se requieren los filtros.");
        }

        if (filtro.fechaInicio() != null && filtro.fechaFin() != null
                && filtro.fechaInicio().isAfter(filtro.fechaFin())) {
            throw new IllegalArgumentException("El rango de fechas es invalido.");
        }

        if (filtro.limite() < 1 || filtro.limite() > 100) {
            throw new IllegalArgumentException("El limite debe estar entre 1 y 100.");
        }

        if (filtro.desplazamiento() < 0) {
            throw new IllegalArgumentException("Desplazamiento invalido.");
        }

        return repositorio.consultar(filtro);
    }
}
