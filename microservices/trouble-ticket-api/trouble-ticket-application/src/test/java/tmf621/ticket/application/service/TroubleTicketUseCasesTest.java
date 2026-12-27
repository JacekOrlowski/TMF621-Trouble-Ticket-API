package tmf621.ticket.application.service;

import org.junit.jupiter.api.Test;
import tmf621.ticket.application.command.AddTroubleTicketNoteCommand;
import tmf621.ticket.application.command.CloseTroubleTicketCommand;
import tmf621.ticket.application.command.CreateTroubleTicketCommand;
import tmf621.ticket.application.exception.TroubleTicketNotFoundException;
import tmf621.ticket.application.query.GetTroubleTicketQuery;
import tmf621.ticket.application.query.ListTroubleTicketsQuery;
import tmf621.ticket.application.result.NoteResult;
import tmf621.ticket.application.result.TroubleTicketResult;
import tmf621.ticket.domain.event.TroubleTicketClosed;
import tmf621.ticket.domain.event.TroubleTicketCreated;
import tmf621.ticket.domain.event.TroubleTicketNoteAdded;
import tmf621.ticket.domain.model.StatusChange;
import tmf621.ticket.domain.model.TroubleTicket;
import tmf621.ticket.domain.valueobject.ExternalIdentifier;
import tmf621.ticket.domain.valueobject.TenantId;
import tmf621.ticket.domain.valueobject.TicketDescription;
import tmf621.ticket.domain.valueobject.TicketDetails;
import tmf621.ticket.domain.valueobject.TroubleTicketId;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static tmf621.ticket.domain.model.TicketStatus.ACKNOWLEDGED;
import static tmf621.ticket.domain.model.TicketStatus.CLOSED;

class TroubleTicketUseCasesTest {
    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final TenantId OWNER = new TenantId("customer");
    private static final TenantId OTHER = new TenantId("other");
    private static final TicketDetails DETAILS = new TicketDetails("TroubleTicket", "Outage",
            new TicketDescription("No connection"), "Major", "Incident", "High",
            List.of(new ExternalIdentifier("INC-42", "CRM", "Incident")), List.of(), List.of());
    private static final CreateTroubleTicketCommand CREATE = new CreateTroubleTicketCommand(OWNER, DETAILS);

    private final InMemoryTroubleTicketRepository repository = new InMemoryTroubleTicketRepository();
    private final RecordingDomainEventPublisher publisher = new RecordingDomainEventPublisher();
    private final TroubleTicketCommandService commands = new TroubleTicketCommandService(repository, publisher, CLOCK);
    private final TroubleTicketQueryService queries = new TroubleTicketQueryService(repository);

    @Test
    void createsAndRetrievesAnAcknowledgedTicket() {
        TroubleTicketResult result = commands.create(CREATE);

        assertEquals(DETAILS, result.details());
        assertEquals(ACKNOWLEDGED, result.status());
        assertEquals(NOW, result.creationDate());
        assertEquals(NOW, result.lastUpdate());
        assertEquals(List.of(new StatusChange(ACKNOWLEDGED, NOW, null)), result.statusChangeHistory());
        assertNull(result.statusChangeReason());
        assertTrue(result.notes().isEmpty());
        assertEquals(result, queries.get(new GetTroubleTicketQuery(OWNER, result.id())));
        assertEquals(1, repository.saves());
        assertEquals(1, publisher.events().size());
        var event = assertInstanceOf(TroubleTicketCreated.class, publisher.events().getFirst());
        assertEquals(result.id(), event.ticketId());
        assertEquals(OWNER, event.tenantId());
        assertEquals(NOW, event.occurredAt());
    }

    @Test
    void repeatedClosureSkipsBothWriteAndPublication() {
        TroubleTicketId id = commands.create(CREATE).id();
        TroubleTicketResult closed = commands.close(new CloseTroubleTicketCommand(OWNER, id, "Restored"));
        TroubleTicketResult retry = commands.close(new CloseTroubleTicketCommand(OWNER, id, "Retry"));

        assertEquals(CLOSED, closed.status());
        assertEquals("Restored", closed.statusChangeReason());
        assertEquals(NOW, closed.statusChangeDate());
        assertEquals(closed, retry);
        assertEquals(closed, queries.get(new GetTroubleTicketQuery(OWNER, id)));
        assertEquals(2, repository.saves());
        assertEquals(2, publisher.events().size());
        var event = assertInstanceOf(TroubleTicketClosed.class, publisher.events().getLast());
        assertEquals(id, event.ticketId());
        assertEquals("Restored", event.reason());
    }

    @Test
    void addsNoteAfterClosureAndReturnsImmutableSnapshots() {
        TroubleTicketId id = commands.create(CREATE).id();
        TroubleTicketResult closed = commands.close(new CloseTroubleTicketCommand(OWNER, id, null));
        NoteResult note = commands.addNote(new AddTroubleTicketNoteCommand(OWNER, id, "agent", "Confirmed"));
        TroubleTicketResult updated = queries.get(new GetTroubleTicketQuery(OWNER, id));

        assertEquals("agent", note.author());
        assertEquals("Confirmed", note.text());
        assertEquals(NOW, note.date());
        assertEquals(List.of(note), updated.notes());
        assertTrue(closed.notes().isEmpty());
        assertEquals(closed.statusChangeHistory(), updated.statusChangeHistory());
        assertThrows(UnsupportedOperationException.class, () -> updated.notes().clear());
        assertThrows(UnsupportedOperationException.class, () -> updated.statusChangeHistory().clear());
        assertEquals(3, publisher.events().size());
        var event = assertInstanceOf(TroubleTicketNoteAdded.class, publisher.events().getLast());
        assertEquals(note.id(), event.noteId());
        assertEquals(id, event.ticketId());
    }

    @Test
    void listsOnlyOwnedTicketsNewestFirstWithoutDeduplicatingExternalIds() {
        var earlier = new TroubleTicketCommandService(repository, publisher,
                Clock.fixed(NOW.minusSeconds(60), ZoneOffset.UTC));
        TroubleTicketResult first = earlier.create(CREATE);
        TroubleTicketResult second = commands.create(CREATE);
        assertTrue(queries.list(new ListTroubleTicketsQuery(OTHER)).isEmpty());
        TroubleTicketResult other = commands.create(new CreateTroubleTicketCommand(OTHER, DETAILS));

        var tickets = queries.list(new ListTroubleTicketsQuery(OWNER));
        assertEquals(List.of(second, first), tickets);
        assertEquals(List.of(other), queries.list(new ListTroubleTicketsQuery(OTHER)));
        assertThrows(UnsupportedOperationException.class, tickets::clear);
        assertEquals(3, repository.saves());
        assertEquals(3, publisher.events().size());
    }

    @Test
    void foreignAndMissingTicketsAreIndistinguishable() {
        TroubleTicketResult original = commands.create(CREATE);
        for (TroubleTicketId id : List.of(original.id(), TroubleTicketId.generate())) {
            assertThrows(TroubleTicketNotFoundException.class,
                    () -> queries.get(new GetTroubleTicketQuery(OTHER, id)));
            assertThrows(TroubleTicketNotFoundException.class,
                    () -> commands.close(new CloseTroubleTicketCommand(OTHER, id, null)));
            assertThrows(TroubleTicketNotFoundException.class,
                    () -> commands.addNote(new AddTroubleTicketNoteCommand(OTHER, id, "agent", "Hello")));
        }
        assertEquals(original, queries.get(new GetTroubleTicketQuery(OWNER, original.id())));
        assertEquals(1, repository.saves());
        assertEquals(1, publisher.events().size());
    }

    @Test
    void invalidNoteDoesNotCauseWriteOrPublication() {
        TroubleTicketId id = commands.create(CREATE).id();
        assertThrows(IllegalArgumentException.class,
                () -> commands.addNote(new AddTroubleTicketNoteCommand(OWNER, id, "agent", "  ")));
        assertEquals(1, repository.saves());
        assertEquals(1, publisher.events().size());
    }

    @Test
    void savesBeforePublishingAndClearsPendingEventsAfterSuccess() {
        var service = new TroubleTicketCommandService(repository, event -> {
            assertNotNull(repository.lastSaved());
            assertEquals(List.of(event), repository.lastSaved().domainEvents());
            publisher.publish(event);
        }, CLOCK);

        service.create(CREATE);

        assertEquals(1, publisher.events().size());
        assertTrue(repository.lastSaved().domainEvents().isEmpty());
    }

    @Test
    void publicationFailurePropagatesWithoutClearingPendingEvents() {
        var failure = new IllegalStateException("Publication failed");
        var service = new TroubleTicketCommandService(repository, event -> {
            throw failure;
        }, CLOCK);

        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.create(CREATE)));
        assertEquals(1, repository.lastSaved().domainEvents().size());
    }

    @Test
    void failedSaveStopsPublication() {
        var failing = new InMemoryTroubleTicketRepository() {
            @Override
            public void save(TroubleTicket ticket) {
                throw new IllegalStateException("Write failed");
            }
        };
        var service = new TroubleTicketCommandService(failing, publisher, CLOCK);
        assertThrows(IllegalStateException.class, () -> service.create(CREATE));
        assertTrue(publisher.events().isEmpty());
    }
}
