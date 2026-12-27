package tmf621.ticket.domain.model;

import org.junit.jupiter.api.Test;
import tmf621.ticket.domain.event.DomainEvent;
import tmf621.ticket.domain.event.TroubleTicketClosed;
import tmf621.ticket.domain.event.TroubleTicketCreated;
import tmf621.ticket.domain.event.TroubleTicketNoteAdded;
import tmf621.ticket.domain.valueobject.TenantId;
import tmf621.ticket.domain.valueobject.TicketDescription;
import tmf621.ticket.domain.valueobject.TicketDetails;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TroubleTicketEventsTest {
    private static final Instant CREATED = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant CLOSED = CREATED.plusSeconds(60);
    private static final TenantId TENANT = new TenantId("customer");
    private static final TicketDetails DETAILS = new TicketDetails("TroubleTicket", "Outage",
            new TicketDescription("No connection"), "Major", "Incident", "High", List.of(), List.of(), List.of());

    private final TroubleTicket ticket = TroubleTicket.create(TENANT, DETAILS, CREATED);

    @Test
    void creationRecordsOneEventWithTicketIdentityAndCreationTime() {
        assertEquals(1, ticket.domainEvents().size());
        var event = assertInstanceOf(TroubleTicketCreated.class, ticket.domainEvents().getFirst());
        assertNotNull(event.eventId());
        assertEquals(ticket.id(), event.ticketId());
        assertEquals(TENANT, event.tenantId());
        assertEquals(CREATED, event.occurredAt());
    }

    @Test
    void repeatedClosureKeepsOnlyTheOriginalClosureEvent() {
        ticket.clearDomainEvents();
        ticket.close("Restored", CLOSED);
        ticket.close("Retry", CLOSED.plusSeconds(1));

        assertEquals(1, ticket.domainEvents().size());
        var event = assertInstanceOf(TroubleTicketClosed.class, ticket.domainEvents().getFirst());
        assertEquals(ticket.id(), event.ticketId());
        assertEquals(TENANT, event.tenantId());
        assertEquals("Restored", event.reason());
        assertEquals(CLOSED, event.occurredAt());
    }

    @Test
    void noteAfterClosureIdentifiesTheNewNote() {
        ticket.close(null, CLOSED);
        ticket.clearDomainEvents();
        Note note = ticket.addNote("agent", "Confirmed", CLOSED.plusSeconds(1));

        assertEquals(1, ticket.domainEvents().size());
        var event = assertInstanceOf(TroubleTicketNoteAdded.class, ticket.domainEvents().getFirst());
        assertEquals(ticket.id(), event.ticketId());
        assertEquals(TENANT, event.tenantId());
        assertEquals(note.id(), event.noteId());
        assertEquals(note.date(), event.occurredAt());
    }

    @Test
    void eventsHaveDistinctIdsAndKeepOperationOrderEvenAtTheSameInstant() {
        Note first = ticket.addNote("agent", "First", CREATED);
        ticket.close(null, CREATED);
        Note second = ticket.addNote("agent", "Second", CREATED);

        List<DomainEvent> events = ticket.domainEvents();
        assertEquals(4, events.stream().map(DomainEvent::eventId).distinct().count());
        assertEquals(4, events.size());
        assertInstanceOf(TroubleTicketCreated.class, events.get(0));
        assertEquals(first.id(), assertInstanceOf(TroubleTicketNoteAdded.class, events.get(1)).noteId());
        assertNull(assertInstanceOf(TroubleTicketClosed.class, events.get(2)).reason());
        assertEquals(second.id(), assertInstanceOf(TroubleTicketNoteAdded.class, events.get(3)).noteId());
    }

    @Test
    void restoringAClosedTicketDoesNotReplayEvents() {
        ticket.close("Restored", CLOSED);
        ticket.addNote("agent", "Confirmed", CLOSED);
        TroubleTicket restored = TroubleTicket.reconstitute(ticket.id(), TENANT, DETAILS,
                ticket.status(), CREATED, ticket.lastUpdate(), ticket.statusChangeHistory(), ticket.notes());

        assertTrue(restored.domainEvents().isEmpty());
        restored.close("Retry", CLOSED);
        assertTrue(restored.domainEvents().isEmpty());
        restored.addNote("agent", "Follow-up", CLOSED.plusSeconds(1));
        assertEquals(1, restored.domainEvents().size());
        assertInstanceOf(TroubleTicketNoteAdded.class, restored.domainEvents().getFirst());
    }

    @Test
    void rejectedChangesLeavePendingEventsUntouched() {
        List<DomainEvent> pending = ticket.domainEvents();
        assertThrows(IllegalArgumentException.class, () -> ticket.addNote("agent", " ", CREATED));
        assertThrows(IllegalArgumentException.class, () -> ticket.close("Early", CREATED.minusSeconds(1)));
        assertEquals(pending, ticket.domainEvents());
    }

    @Test
    void clearingEventsPreservesSnapshotsNotesAndStatusHistory() {
        Note note = ticket.addNote("agent", "Confirmed", CREATED);
        ticket.close("Restored", CLOSED);
        List<DomainEvent> snapshot = ticket.domainEvents();
        List<StatusChange> history = ticket.statusChangeHistory();
        assertThrows(UnsupportedOperationException.class, snapshot::clear);

        ticket.clearDomainEvents();

        assertTrue(ticket.domainEvents().isEmpty());
        assertEquals(3, snapshot.size());
        assertEquals(history, ticket.statusChangeHistory());
        assertEquals(List.of(note), ticket.notes());
    }
}
