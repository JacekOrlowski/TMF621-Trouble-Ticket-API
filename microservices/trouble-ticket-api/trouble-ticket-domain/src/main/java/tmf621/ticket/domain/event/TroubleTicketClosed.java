package tmf621.ticket.domain.event;

import tmf621.ticket.domain.valueobject.TenantId;
import tmf621.ticket.domain.valueobject.TroubleTicketId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record TroubleTicketClosed(
        UUID eventId,
        TroubleTicketId ticketId,
        TenantId tenantId,
        String reason,
        Instant occurredAt
) implements DomainEvent {
    public TroubleTicketClosed {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(ticketId, "ticketId");
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(occurredAt, "occurredAt");
    }
}
