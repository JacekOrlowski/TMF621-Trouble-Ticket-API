package tmf621.api.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tmf621.api.persistence.TroubleTicketEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TroubleTicketRepository extends JpaRepository<TroubleTicketEntity, UUID> {
    Optional<TroubleTicketEntity> findByIdAndTenantId(UUID id, String tenantId);

    List<TroubleTicketEntity> findAllByTenantIdOrderByCreationDateDesc(String tenantId);
}
