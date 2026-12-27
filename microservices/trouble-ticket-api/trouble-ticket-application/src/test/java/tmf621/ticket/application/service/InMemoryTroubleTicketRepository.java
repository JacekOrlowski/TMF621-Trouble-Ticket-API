package tmf621.ticket.application.service;

import tmf621.ticket.application.port.out.TroubleTicketRepository;
import tmf621.ticket.domain.model.TroubleTicket;
import tmf621.ticket.domain.valueobject.TenantId;
import tmf621.ticket.domain.valueobject.TroubleTicketId;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

class InMemoryTroubleTicketRepository implements TroubleTicketRepository {
    private final Map<TroubleTicketId, TroubleTicket> tickets = new HashMap<>();
    private int saves;
    private TroubleTicket lastSaved;

    @Override
    public Optional<TroubleTicket> findByIdAndTenantId(TroubleTicketId id, TenantId tenantId) {
        return Optional.ofNullable(tickets.get(id))
                .filter(ticket -> ticket.tenantId().equals(tenantId))
                .map(this::restore);
    }

    @Override
    public List<TroubleTicket> findAllByTenantId(TenantId tenantId) {
        return tickets.values().stream()
                .filter(ticket -> ticket.tenantId().equals(tenantId))
                .sorted(Comparator.comparing(TroubleTicket::creationDate).reversed())
                .map(this::restore)
                .toList();
    }

    @Override
    public void save(TroubleTicket ticket) {
        tickets.put(ticket.id(), restore(ticket));
        lastSaved = ticket;
        saves++;
    }

    TroubleTicket lastSaved() {
        return lastSaved;
    }

    int saves() {
        return saves;
    }

    // Keep unsaved mutations and pending events out of the stored snapshot.
    private TroubleTicket restore(TroubleTicket ticket) {
        return TroubleTicket.reconstitute(ticket.id(), ticket.tenantId(), ticket.details(), ticket.status(),
                ticket.creationDate(), ticket.lastUpdate(), ticket.statusChangeHistory(), ticket.notes());
    }
}
