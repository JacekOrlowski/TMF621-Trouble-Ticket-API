package tmf621.ticket.domain.model;

import tmf621.ticket.domain.valueobject.NoteId;
import tmf621.ticket.domain.valueobject.TenantId;
import tmf621.ticket.domain.valueobject.TicketDetails;
import tmf621.ticket.domain.valueobject.TroubleTicketId;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

public final class TroubleTicket {
    private final TroubleTicketId id;
    private final TenantId tenantId;
    private final TicketDetails details;
    private final Instant lastUpdate;
    private final List<StatusChange> statusChangeHistory;
    private final List<Note> notes;

    private TroubleTicket(TroubleTicketId id, TenantId tenantId, TicketDetails details,
                          Instant lastUpdate, List<StatusChange> history, List<Note> notes) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.details = Objects.requireNonNull(details, "details");
        this.lastUpdate = Objects.requireNonNull(lastUpdate, "lastUpdate");
        this.statusChangeHistory = List.copyOf(history);
        this.notes = List.copyOf(notes);
        validateHistory();
        validateNotes();
    }

    // Restore existing state without replaying business operations.
    public static TroubleTicket reconstitute(TroubleTicketId id, TenantId tenantId, TicketDetails details,
                                            TicketStatus status, Instant creationDate, Instant lastUpdate,
                                            List<StatusChange> history, List<Note> notes) {
        TroubleTicket ticket = new TroubleTicket(id, tenantId, details, lastUpdate, history, notes);
        if (!ticket.creationDate().equals(creationDate) || ticket.status() != status) {
            throw new IllegalArgumentException("Ticket state does not match status history");
        }
        return ticket;
    }

    private void validateHistory() {
        if (statusChangeHistory.isEmpty() || statusChangeHistory.getFirst().status() != TicketStatus.ACKNOWLEDGED) {
            throw new IllegalArgumentException("History must start with an acknowledged ticket");
        }
        if (statusChangeHistory.size() > 2 || (statusChangeHistory.size() == 2 && status() != TicketStatus.CLOSED)) {
            throw new IllegalArgumentException("Only one transition to closed is allowed");
        }
        Instant latestChange = statusChangeHistory.getLast().changedAt();
        if (latestChange.isBefore(creationDate()) || latestChange.isAfter(lastUpdate)) {
            throw new IllegalArgumentException("Invalid status change time");
        }
    }

    private void validateNotes() {
        var ids = new HashSet<NoteId>();
        for (Note note : notes) {
            if (!ids.add(note.id())) {
                throw new IllegalArgumentException("Duplicate note ID");
            }
            if (note.date().isBefore(creationDate()) || note.date().isAfter(lastUpdate)) {
                throw new IllegalArgumentException("Invalid note time");
            }
        }
    }

    public TroubleTicketId id() {
        return id;
    }

    public TenantId tenantId() {
        return tenantId;
    }

    public TicketDetails details() {
        return details;
    }

    public Instant creationDate() {
        return statusChangeHistory.getFirst().changedAt();
    }

    public TicketStatus status() {
        return statusChangeHistory.getLast().status();
    }

    public Instant lastUpdate() {
        return lastUpdate;
    }

    public List<StatusChange> statusChangeHistory() {
        return statusChangeHistory;
    }

    public List<Note> notes() {
        return notes;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof TroubleTicket ticket && id.equals(ticket.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
