package cr.petmatchcr.aportes;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface AporteRepository extends JpaRepository<Aporte, UUID>, JpaSpecificationExecutor<Aporte> {
}