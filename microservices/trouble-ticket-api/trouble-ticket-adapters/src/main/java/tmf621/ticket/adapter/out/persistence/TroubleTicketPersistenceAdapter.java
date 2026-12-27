package tmf621.ticket.adapter.out.persistence;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tmf621.ticket.application.port.out.TroubleTicketRepository;
import tmf621.ticket.domain.model.TroubleTicket;
import tmf621.ticket.domain.valueobject.TenantId;
import tmf621.ticket.domain.valueobject.TroubleTicketId;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional(propagation = Propagation.MANDATORY)
class TroubleTicketPersistenceAdapter implements TroubleTicketRepository {
    private final TroubleTicketJpaRepository repository;
    private final TroubleTicketPersistenceMapper mapper;

    TroubleTicketPersistenceAdapter(TroubleTicketJpaRepository repository, TroubleTicketPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Optional<TroubleTicket> findByIdAndTenantId(TroubleTicketId id, TenantId tenantId) {
        return repository.findByIdAndTenantId(id.value(), tenantId.value()).map(mapper::toDomain);
    }

    @Override
    public List<TroubleTicket> findAllByTenantId(TenantId tenantId) {
        return repository.findAllByTenantIdOrderByCreationDateDesc(tenantId.value()).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void save(TroubleTicket ticket) {
        var entity = repository.findByIdAndTenantId(ticket.id().value(), ticket.tenantId().value())
                .orElseGet(() -> mapper.newEntity(ticket));
        mapper.updateState(ticket, entity);
        if (entity.getVersion() == null) {
            repository.save(entity);
        }
    }
}
