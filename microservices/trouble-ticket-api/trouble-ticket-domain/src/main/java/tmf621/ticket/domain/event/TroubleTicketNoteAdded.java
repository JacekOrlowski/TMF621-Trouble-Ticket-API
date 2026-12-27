package tmf621.ticket.domain.event;

import tmf621.ticket.domain.valueobject.NoteId;
import tmf621.ticket.domain.valueobject.TenantId;
import tmf621.ticket.domain.valueobject.TroubleTicketId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record TroubleTicketNoteAdded(
        UUID eventId,
        TroubleTicketId ticketId,
        TenantId tenantId,
        NoteId noteId,
        Instant occurredAt
) implements DomainEvent {
    public TroubleTicketNoteAdded {
        Objects.requireNonNull(eventId, "eventId");
        Objects.requireNonNull(ticketId, "ticketId");
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(noteId, "noteId");
        Objects.requireNonNull(occurredAt, "occurredAt");
    }
}
