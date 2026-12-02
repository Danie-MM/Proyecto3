package cr.petmatchcr.acceso;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import cr.petmatchcr.acceso.api.AuditoriaApi;
import cr.petmatchcr.acceso.services.AuditoriaOperacionesService;
import cr.petmatchcr.acceso.entities.ResultadoAuditoria;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Pruebas de auditoria de operaciones.
 */
class AuditoriaOperacionesTest {

    private final AuditoriaApi auditoria = mock(AuditoriaApi.class);
    private final AuditoriaOperacionesService servicio = new AuditoriaOperacionesService(auditoria);
    private final UUID actor = UUID.randomUUID();
    private final UUID recurso = UUID.randomUUID();

    @Test
    void registrarPago() {
        servicio.registrarPago(actor, recurso);
        verificarEvento("PAGO_CONFIRMADO", "PAGO");
    }

    @Test
    void registrarEntrega() {
        servicio.registrarEntrega(actor, recurso);
        verificarEvento("ENTREGA_CONFIRMADA", "ENTREGA");
    }

    @Test
    void registrarCorreccionClinica() {
        servicio.registrarCorreccionClinica(actor, recurso);
        verificarEvento("CORRECCION_CLINICA", "EVENTO_VETERINARIO");
    }

    private void verificarEvento(String evento, String tipoRecurso) {
        verify(auditoria).registrarEventoSensible(argThat(e ->
                e.tipoEvento().equals(evento)
                && e.recursoTipo().equals(tipoRecurso)
                && e.actorUsuarioId().equals(actor)
                && e.recursoId().equals(recurso)
                && e.resultado() == ResultadoAuditoria.EXITO));
    }
}