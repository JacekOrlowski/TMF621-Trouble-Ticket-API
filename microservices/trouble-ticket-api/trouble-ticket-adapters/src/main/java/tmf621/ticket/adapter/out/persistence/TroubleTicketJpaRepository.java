package tmf621.ticket.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import tmf621.ticket.adapter.out.persistence.entity.TroubleTicketEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface TroubleTicketJpaRepository extends JpaRepository<TroubleTicketEntity, UUID> {
    Optional<TroubleTicketEntity> findByIdAndTenantId(UUID id, String tenantId);

    List<TroubleTicketEntity> findAllByTenantIdOrderByCreationDateDesc(String tenantId);
}
