package cr.petmatchcr.acceso.repositories;

import cr.petmatchcr.acceso.entities.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Versión 01
 * Autora: Daniela Morales
 *
 * Descripción: Esta interfaz de consultas
 * sobre los usuarios registrados
 */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /**
     * Busca un usuario por medio del correo
     */

    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByEmailIgnoreCase(String email);

    /**
     * Busca un usuario por correo y verifica
     * que la cuenta este activa
     */

    Optional<Usuario> findByEmailAndActivoTrue(String email);

    /**
     * Busca un usuario por su identificador público
     */

    Optional<Usuario> findByIdPublico(UUID idPublico);

    /**
     * Busca usuarios activos por su nombre.
     * @param nombre Nombre del usuario.
     * @return Lista de usuarios encontrados.
     */
    List<Usuario> findTop20ByNombreCompletoContainingIgnoreCaseAndActivoTrueOrderByNombreCompletoAsc(String nombre);

    /** Consulta las solicitudes de refugio pendientes. */
    List<Usuario> findByEstadoSolicitudRefugioAndActivoTrueOrderByNombreCompletoAsc(String estado);

    /** Bloquea el usuario durante la revisión de su solicitud. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<Usuario> findOneByIdPublico(UUID idPublico);

    /** Bloquea el usuario durante el registro de su solicitud. */
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<Usuario> findOneByEmail(String email);
}