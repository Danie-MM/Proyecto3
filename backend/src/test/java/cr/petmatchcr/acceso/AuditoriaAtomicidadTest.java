package cr.petmatchcr.acceso;

import cr.petmatchcr.acceso.entities.Usuario;
import cr.petmatchcr.acceso.entities.RolUsuario;
import cr.petmatchcr.acceso.repositories.UsuarioRepository;
import cr.petmatchcr.acceso.repositories.AuditoriaRepository;
import cr.petmatchcr.security.SesionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import cr.petmatchcr.acceso.api.IdentidadActual;
import cr.petmatchcr.acceso.services.OrganizacionService;
import java.util.Optional;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.clearInvocations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

/**
 * @author Daniela Morales
 * @version 1.0
 * @description Pruebas de reversion de operaciones cuando falla la auditoria.
 */
@SpringBootTest
@ActiveProfiles("test")
class AuditoriaAtomicidadTest {

    @Autowired SesionService sesiones;
    @Autowired UsuarioRepository usuarios;
    @Autowired JdbcTemplate jdbc;
    @Autowired OrganizacionService organizaciones;
    @MockitoBean IdentidadActual identidad;
    @MockitoBean AuditoriaRepository repositorio;

    /**
     * Comprueba que la sesion siga activa si falla la auditoria.
     */
    @Test
    void revertirCierreSinAuditoria() {
        Usuario usuario = new Usuario();
        usuario.setNombreCompleto("Usuario Prueba");
        usuario.setEmail(UUID.randomUUID() + "@ejemplo.com");
        usuario.setFechaNacimiento(LocalDate.of(2000, 1, 1));
        usuario.setRol(RolUsuario.ADOPTANTE);
        usuario.setActivo(true);
        usuario = usuarios.saveAndFlush(usuario);

        String email = usuario.getEmail();
        String id = sesiones.crear(email, Instant.now().plusSeconds(3600));

        try {
            assertThat(sesiones.validarYActualizar(id, email)).isTrue();

            doThrow(new DataAccessResourceFailureException("Fallo simulado"))
                    .when(repositorio).registrar(any());

            assertThrows(DataAccessResourceFailureException.class,
                    () -> sesiones.revocar(id, email));

            Boolean revocada = jdbc.queryForObject(
                    "SELECT revocada FROM sesiones_acceso WHERE id = ?",
                    Boolean.class, id);

            assertThat(revocada).isFalse();
            assertThat(sesiones.validarYActualizar(id, email)).isTrue();
        } finally {
            jdbc.update("DELETE FROM sesiones_acceso WHERE id = ?", id);
            usuarios.deleteById(usuario.getId());
        }
    }

    /**
     * Crea un usuario para las pruebas de permisos.
     */
    private Usuario crearUsuarioPrueba() {
        Usuario usuario = new Usuario();
        usuario.setNombreCompleto("Usuario Prueba");
        usuario.setEmail(UUID.randomUUID() + "@ejemplo.com");
        usuario.setFechaNacimiento(LocalDate.of(2000, 1, 1));
        usuario.setRol(RolUsuario.REFUGIO);
        usuario.setActivo(true);
        return usuarios.saveAndFlush(usuario);
    }


    /**
     * Consulta el permiso almacenado en la base de datos.
     */
    private boolean consultarPermiso(UUID organizacionId, Usuario usuario) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT puede_administrar FROM organizacion_miembros WHERE organizacion_id = ? AND usuario_id = ?",
                Boolean.class, organizacionId, usuario.getId()));
    }


    private void comprobarReversionPermiso(boolean permisoInicial) {
        Usuario administrador = crearUsuarioPrueba();
        Usuario miembro = crearUsuarioPrueba();
        UUID organizacionId = null;

        try {
            when(identidad.usuarioActual()).thenReturn(Optional.of(administrador.getIdPublico()));
            organizacionId = organizaciones.crear("Refugio de prueba").getId();
            organizaciones.agregarMiembro(organizacionId, miembro.getIdPublico(), permisoInicial, null);

            assertThat(consultarPermiso(organizacionId, miembro)).isEqualTo(permisoInicial);

            clearInvocations(repositorio);
            doThrow(new DataAccessResourceFailureException("Fallo simulado"))
                    .when(repositorio).registrar(any());

            UUID id = organizacionId;
            assertThrows(DataAccessResourceFailureException.class,
                    () -> organizaciones.cambiarPermiso(id, miembro.getIdPublico(), !permisoInicial, permisoInicial ? "Cambio de responsabilidades" : null));

            verify(repositorio).registrar(any());
            assertThat(consultarPermiso(id, miembro)).isEqualTo(permisoInicial);
        } finally {
            if (organizacionId != null) {
                jdbc.update("DELETE FROM organizacion_miembros WHERE organizacion_id = ?", organizacionId);
                jdbc.update("DELETE FROM organizaciones WHERE id = ?", organizacionId);
            }
            usuarios.deleteById(miembro.getId());
            usuarios.deleteById(administrador.getId());
        }
    }


    /**
     * Comprueba que no se otorgue el permiso si falla la auditoria.
     */
    @Test
    void revertirPermisoOtorgado() {
        comprobarReversionPermiso(false);
    }

    /**
     * Comprueba que el permiso siga activo si falla la auditoria.
     */
    @Test
    void revertirPermisoRevocado() {
        comprobarReversionPermiso(true);
    }

}
