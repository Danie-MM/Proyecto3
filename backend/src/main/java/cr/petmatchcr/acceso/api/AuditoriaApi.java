package cr.petmatchcr.acceso.api;

import cr.petmatchcr.acceso.dto.EventoAuditoriaRequest;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Permite registrar operaciones sensibles desde los diferentes modulos.
 */
public interface AuditoriaApi {

    /**
     * Registra un evento de una operacion sensible.
     * @param evento Datos del evento que se desea registrar.
     */
    void registrarEventoSensible(EventoAuditoriaRequest evento);
}
