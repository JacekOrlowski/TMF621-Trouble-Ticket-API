package tmf621.ticket.application.port.out;

import tmf621.ticket.domain.model.TroubleTicket;
import tmf621.ticket.domain.valueobject.TenantId;
import tmf621.ticket.domain.valueobject.TroubleTicketId;

import java.util.List;
import java.util.Optional;

public interface TroubleTicketRepository {
    Optional<TroubleTicket> findByIdAndTenantId(TroubleTicketId id, TenantId tenantId);

    /** Returns only the given tenant's tickets, newest creation date first. */
    List<TroubleTicket> findAllByTenantId(TenantId tenantId);

    void save(TroubleTicket ticket);
}
