package cr.petmatchcr.acceso;

import java.time.LocalDate;

import java.time.Instant;

import cr.petmatchcr.acceso.repositories.UsuarioRepository;

import cr.petmatchcr.acceso.entities.RolUsuario;

import cr.petmatchcr.acceso.entities.Usuario;

import cr.petmatchcr.security.SesionService;

import cr.petmatchcr.acceso.dto.EventoAuditoriaRequest;
import cr.petmatchcr.acceso.dto.FiltroAuditoria;
import cr.petmatchcr.acceso.entities.TipoActor;
import cr.petmatchcr.acceso.entities.ResultadoAuditoria;
import cr.petmatchcr.acceso.services.AuditoriaService;
import cr.petmatchcr.security.IntentosAccesoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Pruebas de registro y consulta de auditoria.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuditoriaIntegrationTest {

    @Autowired AuditoriaService auditoria;
    @Autowired IntentosAccesoService intentos;
    @Autowired SesionService sesiones;
    @Autowired UsuarioRepository usuarios;

    @Test
    void registrarEvento() {
        UUID recursoId = UUID.randomUUID();
        UUID trazaId = UUID.randomUUID();

        EventoAuditoriaRequest evento = new EventoAuditoriaRequest(
                null, TipoActor.SISTEMA, "PRUEBA_AUDITORIA",
                "SISTEMA", recursoId, ResultadoAuditoria.EXITO,
                trazaId, "Registro de prueba");

        auditoria.registrarEventoSensible(evento);

        FiltroAuditoria filtro = new FiltroAuditoria(
                null, null, "PRUEBA_AUDITORIA",
                "SISTEMA", recursoId, 10, 0);

        var eventos = auditoria.consultar(filtro);

        assertThat(eventos).hasSize(1);
        assertThat(eventos.get(0).trazaId()).isEqualTo(trazaId);
        assertThat(eventos.get(0).resultado()).isEqualTo(ResultadoAuditoria.EXITO);
    }

    @Test
    void consultarFechasInvalidas() {
        OffsetDateTime fecha = OffsetDateTime.now();

        FiltroAuditoria filtro = new FiltroAuditoria(
                fecha, fecha.minusDays(1), null, null, null, 10, 0);

        assertThrows(IllegalArgumentException.class,
                () -> auditoria.consultar(filtro));
    }

    @Test
    void registrarSinActor() {
        EventoAuditoriaRequest evento = new EventoAuditoriaRequest(
                null, TipoActor.USUARIO, "PRUEBA_AUDITORIA",
                "SISTEMA", null, ResultadoAuditoria.EXITO,
                UUID.randomUUID(), "Registro de prueba");

        assertThrows(IllegalArgumentException.class,
                () -> auditoria.registrarEventoSensible(evento));
    }

    @Test
    void consultarLimiteInvalido() {
        FiltroAuditoria filtro = new FiltroAuditoria(
                null, null, null, null, null, 0, 0);

        assertThrows(IllegalArgumentException.class,
                () -> auditoria.consultar(filtro));
    }

    /**
     * Comprueba el registro de un intento fallido.
     */
    @Test
    void registrarIntentoFallido() {
        String origen = UUID.randomUUID().toString();
        FiltroAuditoria filtro = new FiltroAuditoria(
                null, null, "LOGIN_FALLIDO", "ACCESO", null, 100, 0);

        var anteriores = auditoria.consultar(filtro);
        intentos.fallo(origen);
        var eventos = auditoria.consultar(filtro);

        assertThat(eventos).anySatisfy(evento -> {
            assertThat(anteriores).doesNotContain(evento);
            assertThat(evento.tipoActor()).isEqualTo(TipoActor.ANONIMO);
            assertThat(evento.resultado()).isEqualTo(ResultadoAuditoria.RECHAZADO);
            assertThat(evento.actorUsuarioId()).isNull();
        });
        assertThat(intentos.bloqueado(origen)).isFalse();
    }

    /**
     * Comprueba el bloqueo despues de cinco intentos fallidos.
     */
    @Test
    void registrarBloqueoTemporal() {
        String origen = UUID.randomUUID().toString();
        FiltroAuditoria filtro = new FiltroAuditoria(
                null, null, "ACCESO_BLOQUEADO", "ACCESO", null, 100, 0);

        var anteriores = auditoria.consultar(filtro);

        for (int i = 0; i < 4; i++) {
            intentos.fallo(origen);
            assertThat(intentos.bloqueado(origen)).isFalse();
        }

        intentos.fallo(origen);
        assertThat(intentos.bloqueado(origen)).isTrue();

        var eventos = auditoria.consultar(filtro);
        assertThat(eventos).anySatisfy(evento -> {
            assertThat(anteriores).doesNotContain(evento);
            assertThat(evento.resultado()).isEqualTo(ResultadoAuditoria.RECHAZADO);
        });

        intentos.fallo(origen);
        assertThat(auditoria.consultar(filtro)).isEqualTo(eventos);
    }

    /**
     * Crea un usuario para las pruebas de sesion.
     * @return Usuario registrado.
     */
    private Usuario crearUsuario() {
        Usuario usuario = new Usuario();
        usuario.setNombreCompleto("Usuario Prueba");
        usuario.setEmail(UUID.randomUUID() + "@ejemplo.com");
        usuario.setFechaNacimiento(LocalDate.of(2000, 1, 1));
        usuario.setRol(RolUsuario.ADOPTANTE);
        usuario.setActivo(true);
        return usuarios.saveAndFlush(usuario);
    }

    /**
     * Comprueba que el cierre de sesion quede registrado.
     */
    @Test
    void registrarCierreSesion() {
        Usuario usuario = crearUsuario();
        String id = sesiones.crear(usuario.getEmail(), Instant.now().plusSeconds(3600));

        sesiones.revocar(id, usuario.getEmail());

        FiltroAuditoria filtro = new FiltroAuditoria(
                null, null, "CIERRE_SESION", "USUARIO",
                usuario.getIdPublico(), 10, 0);

        var eventos = auditoria.consultar(filtro);
        assertThat(eventos).hasSize(1);
        assertThat(eventos.get(0).actorUsuarioId()).isEqualTo(usuario.getIdPublico());
        assertThat(eventos.get(0).resultado()).isEqualTo(ResultadoAuditoria.EXITO);
        assertThat(sesiones.validarYActualizar(id, usuario.getEmail())).isFalse();
    }

    /**
     * Comprueba que una sesion no genere dos eventos de cierre.
     */
    @Test
    void evitarCierreDuplicado() {
        Usuario usuario = crearUsuario();
        String id = sesiones.crear(usuario.getEmail(), Instant.now().plusSeconds(3600));

        sesiones.revocar(id, usuario.getEmail());
        sesiones.revocar(id, usuario.getEmail());

        FiltroAuditoria filtro = new FiltroAuditoria(
                null, null, "CIERRE_SESION", "USUARIO",
                usuario.getIdPublico(), 10, 0);

        assertThat(auditoria.consultar(filtro)).hasSize(1);
    }
}
