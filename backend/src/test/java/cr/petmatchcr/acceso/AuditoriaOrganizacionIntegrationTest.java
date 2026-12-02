package cr.petmatchcr.acceso;

import cr.petmatchcr.acceso.entities.RolUsuario;
import cr.petmatchcr.acceso.entities.Usuario;
import cr.petmatchcr.acceso.repositories.UsuarioRepository;
import cr.petmatchcr.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Version 01
 * Autora: Daniela Morales
 *
 * Descripcion: Pruebas de auditoria de organizaciones y permisos.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuditoriaOrganizacionIntegrationTest {

    @Autowired MockMvc http;
    @Autowired UsuarioRepository usuarios;
    @Autowired JwtService jwt;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;

    private final String ruta = "/api/v1/organizaciones";

    private Usuario crearUsuario() {
        Usuario usuario = new Usuario();
        usuario.setNombreCompleto("Usuario de prueba");
        usuario.setEmail("prueba-" + UUID.randomUUID() + "@example.test");
        usuario.setRol(RolUsuario.REFUGIO);
        return usuarios.saveAndFlush(usuario);
    }

    private String token(Usuario usuario) {
        return "Bearer " + jwt.generarToken(usuario.getEmail(), usuario.getRol().name());
    }

    private int contarEventos(String id, String tipoEvento) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM evento_auditoria WHERE recurso_id = ? AND tipo_evento = ?",
                Integer.class, UUID.fromString(id), tipoEvento);
    }

    @Test
    void auditarCreacion() throws Exception {
        Usuario creador = crearUsuario();
        String id = crearOrganizacion(creador);

        assertThat(contarEventos(id, "ORGANIZACION_CREADA")).isEqualTo(1);
        assertThat(contarEventos(id, "PERMISO_OTORGADO")).isEqualTo(1);

        Integer trazas = jdbc.queryForObject(
                "SELECT COUNT(DISTINCT traza_id) FROM evento_auditoria WHERE recurso_id = ?",
                Integer.class, UUID.fromString(id));

        assertThat(trazas).isEqualTo(1);
    }

    @Test
    void auditarNuevoMiembro() throws Exception {
        Usuario creador = crearUsuario();
        Usuario miembro = crearUsuario();
        String id = crearOrganizacion(creador);

        agregarMiembro(id, creador, miembro, false);

        assertThat(contarEventos(id, "MIEMBRO_AGREGADO")).isEqualTo(1);
    }

    @Test
    void auditarCambioPermiso() throws Exception {
        Usuario creador = crearUsuario();
        Usuario miembro = crearUsuario();
        String id = crearOrganizacion(creador);

        agregarMiembro(id, creador, miembro, false);
        cambiarPermiso(id, creador, miembro, true);

        assertThat(contarEventos(id, "PERMISO_OTORGADO")).isEqualTo(2);

        cambiarPermiso(id, creador, miembro, false);

        String resumen = jdbc.queryForObject(
                "SELECT resumen_seguro FROM evento_auditoria WHERE recurso_id = ? AND tipo_evento = 'PERMISO_REVOCADO' AND actor_usuario_id = ? AND creado_en IS NOT NULL",
                String.class, UUID.fromString(id), creador.getIdPublico());

        assertThat(resumen).contains("Cambio de responsabilidades");

        assertThat(contarEventos(id, "PERMISO_REVOCADO")).isEqualTo(1);
    }

    @Test
    void auditarReactivacion() throws Exception {
        Usuario creador = crearUsuario();
        Usuario miembro = crearUsuario();
        String id = crearOrganizacion(creador);

        agregarMiembro(id, creador, miembro, true);

        http.perform(delete(ruta + "/" + id + "/miembros/"
                + miembro.getIdPublico()).with(csrf())
                .header("Authorization", token(creador))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"motivo\":\"Cambio de responsabilidades\"}"))
                .andExpect(status().isNoContent());

        assertThat(contarEventos(id, "MIEMBRO_DESACTIVADO")).isEqualTo(1);
        assertThat(contarEventos(id, "PERMISO_REVOCADO")).isEqualTo(1);

        agregarMiembro(id, creador, miembro, false);

        assertThat(contarEventos(id, "MIEMBRO_REACTIVADO")).isEqualTo(1);
    }

    @Test
    void evitarEventosDuplicados() throws Exception {
        Usuario creador = crearUsuario();
        Usuario miembro = crearUsuario();
        String id = crearOrganizacion(creador);

        agregarMiembro(id, creador, miembro, false);
        cambiarPermiso(id, creador, miembro, true);
        cambiarPermiso(id, creador, miembro, true);

        assertThat(contarEventos(id, "PERMISO_OTORGADO")).isEqualTo(2);
    }

    @Test
    void rechazarCambioSinPermiso() throws Exception {
        Usuario creador = crearUsuario();
        Usuario miembro = crearUsuario();
        Usuario externo = crearUsuario();
        String id = crearOrganizacion(creador);

        agregarMiembro(id, creador, miembro, false);

        http.perform(put(ruta + "/" + id + "/miembros/"
                + miembro.getIdPublico() + "/permiso").with(csrf())
                .header("Authorization", token(externo))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"administrador\":true}"))
                .andExpect(status().isForbidden());

        assertThat(contarEventos(id, "PERMISO_OTORGADO")).isEqualTo(1);
    }

    @Test
    void rechazarRevocacionSinMotivo() throws Exception {
        Usuario creador = crearUsuario();
        Usuario miembro = crearUsuario();
        String id = crearOrganizacion(creador);

        agregarMiembro(id, creador, miembro, true);

        String rutaMiembro = ruta + "/" + id + "/miembros/" + miembro.getIdPublico();

        http.perform(put(rutaMiembro + "/permiso").with(csrf())
                .header("Authorization", token(creador))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"administrador\":false}"))
                .andExpect(status().isBadRequest());

        http.perform(delete(rutaMiembro).with(csrf())
                .header("Authorization", token(creador)))
                .andExpect(status().isBadRequest());

        String cuerpo = "{\"usuarioId\":\"" + miembro.getIdPublico()
                + "\",\"administrador\":false}";

        http.perform(post(ruta + "/" + id + "/miembros").with(csrf())
                .header("Authorization", token(creador))
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo))
                .andExpect(status().isBadRequest());

        http.perform(get(ruta + "/" + id + "/miembros")
                .header("Authorization", token(miembro)))
                .andExpect(status().isOk());

        assertThat(contarEventos(id, "PERMISO_REVOCADO")).isZero();
    }

    @Test
    void rechazarMotivoInvalido() throws Exception {
        Usuario creador = crearUsuario();
        Usuario miembro = crearUsuario();
        String id = crearOrganizacion(creador);

        agregarMiembro(id, creador, miembro, true);

        String permiso = ruta + "/" + id + "/miembros/" + miembro.getIdPublico() + "/permiso";

        for (String motivo : new String[]{"", "   ", "a".repeat(251), "Motivo no autorizado"}) {
            http.perform(put(permiso).with(csrf())
                    .header("Authorization", token(creador))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"administrador\":false,\"motivo\":\"" + motivo + "\"}"))
                    .andExpect(status().isBadRequest());
        }

        http.perform(get(ruta + "/" + id + "/miembros")
                .header("Authorization", token(miembro)))
                .andExpect(status().isOk());

        assertThat(contarEventos(id, "PERMISO_REVOCADO")).isZero();
    }

    private String crearOrganizacion(Usuario usuario) throws Exception {
        var respuesta = http.perform(post(ruta).with(csrf())
                .header("Authorization", token(usuario))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nombre\":\"Refugio de prueba\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        return json.readTree(respuesta.getResponse().getContentAsString())
                .get("id").asText();
    }


    private void agregarMiembro(String id, Usuario creador, Usuario miembro, boolean administrador) throws Exception {
        String cuerpo = "{\"usuarioId\":\"" + miembro.getIdPublico()
                + "\",\"administrador\":" + administrador + "}";

        http.perform(post(ruta + "/" + id + "/miembros").with(csrf())
                .header("Authorization", token(creador))
                .contentType(MediaType.APPLICATION_JSON)
                .content(cuerpo))
                .andExpect(status().isNoContent());
    }


    private void cambiarPermiso(String id, Usuario creador, Usuario miembro, boolean administrador) throws Exception {
        http.perform(put(ruta + "/" + id + "/miembros/"
                + miembro.getIdPublico() + "/permiso").with(csrf())
                .header("Authorization", token(creador))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"administrador\":" + administrador + (administrador ? "}" : ",\"motivo\":\"Cambio de responsabilidades\"}")))
                .andExpect(status().isNoContent());
    }

}