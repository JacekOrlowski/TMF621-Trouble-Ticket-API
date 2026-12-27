package tmf621.ticket.application.query;

import tmf621.ticket.domain.valueobject.TenantId;
import tmf621.ticket.domain.valueobject.TroubleTicketId;

import java.util.Objects;

public record GetTroubleTicketQuery(TenantId tenantId, TroubleTicketId ticketId) {
    public GetTroubleTicketQuery {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(ticketId, "ticketId");
    }
}
