package tmf621.ticket.domain.model;

import tmf621.ticket.domain.event.DomainEvent;
import tmf621.ticket.domain.event.TroubleTicketClosed;
import tmf621.ticket.domain.event.TroubleTicketCreated;
import tmf621.ticket.domain.event.TroubleTicketNoteAdded;
import tmf621.ticket.domain.valueobject.NoteId;
import tmf621.ticket.domain.valueobject.TenantId;
import tmf621.ticket.domain.valueobject.TicketDetails;
import tmf621.ticket.domain.valueobject.TroubleTicketId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class TroubleTicket {
    private final TroubleTicketId id;
    private final TenantId tenantId;
    private final TicketDetails details;
    private Instant lastUpdate;
    private final List<StatusChange> statusChangeHistory;
    private final List<Note> notes;
    private final List<DomainEvent> domainEvents = new ArrayList<>();

    private TroubleTicket(TroubleTicketId id, TenantId tenantId, TicketDetails details,
                          Instant lastUpdate, List<StatusChange> history, List<Note> notes) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.details = Objects.requireNonNull(details, "details");
        this.lastUpdate = Objects.requireNonNull(lastUpdate, "lastUpdate");
        this.statusChangeHistory = new ArrayList<>(history);
        this.notes = new ArrayList<>(notes);
        validateHistory();
        validateNotes();
    }

    public static TroubleTicket create(TenantId tenantId, TicketDetails details, Instant now) {
        // Restored v1 values follow the original regex. New writes also reject Unicode whitespace.
        if (details.description().value().isBlank() || details.severity().isBlank() || details.ticketType().isBlank()) {
            throw new IllegalArgumentException("Description, severity and ticket type are required");
        }
        StatusChange initial = new StatusChange(TicketStatus.ACKNOWLEDGED, now, null);
        TroubleTicketId id = TroubleTicketId.generate();
        TroubleTicket ticket = new TroubleTicket(id, tenantId, details, now, List.of(initial), List.of());
        ticket.domainEvents.add(new TroubleTicketCreated(UUID.randomUUID(), id, tenantId, now));
        return ticket;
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

    /** Returns false when the ticket was already closed and no write is needed. */
    public boolean close(String reason, Instant now) {
        if (status() == TicketStatus.CLOSED) {
            return false;
        }
        validateUpdateTime(now);
        statusChangeHistory.add(new StatusChange(TicketStatus.CLOSED, now, reason));
        lastUpdate = now;
        domainEvents.add(new TroubleTicketClosed(UUID.randomUUID(), id, tenantId, reason, now));
        return true;
    }

    public Note addNote(String author, String text, Instant now) {
        validateUpdateTime(now);
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Note text is required");
        }
        Note note = new Note(NoteId.generate(), author, text, now);
        notes.add(note);
        lastUpdate = now;
        domainEvents.add(new TroubleTicketNoteAdded(UUID.randomUUID(), id, tenantId, note.id(), now));
        return note;
    }

    public List<DomainEvent> domainEvents() {
        return List.copyOf(domainEvents);
    }

    public void clearDomainEvents() {
        domainEvents.clear();
    }

    private void validateUpdateTime(Instant now) {
        if (Objects.requireNonNull(now, "now").isBefore(lastUpdate)) {
            throw new IllegalArgumentException("Update time cannot precede the last update");
        }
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
        return List.copyOf(statusChangeHistory);
    }

    public List<Note> notes() {
        return List.copyOf(notes);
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
