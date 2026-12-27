package tmf621.ticket.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import tmf621.ticket.domain.valueobject.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static tmf621.ticket.domain.model.TicketStatus.ACKNOWLEDGED;
import static tmf621.ticket.domain.model.TicketStatus.CLOSED;

class TroubleTicketTest {
    private static final Instant CREATED = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant UPDATED = CREATED.plusSeconds(60);
    private static final StatusChange INITIAL = new StatusChange(ACKNOWLEDGED, CREATED, null);
    private static final StatusChange CLOSURE = new StatusChange(CLOSED, CREATED.plusSeconds(30), "Restored");
    private static final TenantId TENANT = new TenantId("customer");
    private static final TicketDetails DETAILS = new TicketDetails("TroubleTicket", "Outage",
            new TicketDescription("No connection"), "Major", "Incident", "High", List.of(), List.of(), List.of());

    private final TroubleTicketId id = TroubleTicketId.generate();

    @Test
    void restoresClosedTicketWithLaterNoteWithoutReplayingHistory() {
        var history = new ArrayList<>(List.of(INITIAL, CLOSURE));
        var note = new Note(NoteId.generate(), "agent", "Confirmed", UPDATED);
        var notes = new ArrayList<>(List.of(note));
        TroubleTicket ticket = TroubleTicket.reconstitute(id, TENANT, DETAILS, CLOSED, CREATED, UPDATED, history, notes);
        history.clear();
        notes.clear();

        assertEquals(id, ticket.id());
        assertEquals(TENANT, ticket.tenantId());
        assertEquals(DETAILS, ticket.details());
        assertEquals(CREATED, ticket.creationDate());
        assertEquals(UPDATED, ticket.lastUpdate());
        assertEquals(CLOSED, ticket.status());
        assertEquals(List.of(INITIAL, CLOSURE), ticket.statusChangeHistory());
        assertEquals(List.of(note), ticket.notes());
        assertEquals("Confirmed", ticket.notes().getFirst().text());
        assertEquals("agent", ticket.notes().getFirst().author());
        assertEquals(UPDATED, ticket.notes().getFirst().date());
        assertThrows(UnsupportedOperationException.class, () -> ticket.statusChangeHistory().clear());
        assertThrows(UnsupportedOperationException.class, () -> ticket.notes().clear());
    }

    @Test
    void ticketIdentitySurvivesStatusChanges() {
        TroubleTicket open = TroubleTicket.reconstitute(id, TENANT, DETAILS, ACKNOWLEDGED,
                CREATED, CREATED, List.of(INITIAL), List.of());
        TroubleTicket closed = TroubleTicket.reconstitute(id, TENANT, DETAILS, CLOSED,
                CREATED, CLOSURE.changedAt(), List.of(INITIAL, CLOSURE), List.of());
        assertEquals(open, closed);
        assertEquals(open.hashCode(), closed.hashCode());
        assertNotEquals(open, TroubleTicket.reconstitute(TroubleTicketId.generate(), TENANT, DETAILS,
                ACKNOWLEDGED, CREATED, CREATED, List.of(INITIAL), List.of()));
    }

    @Test
    void rejectsMissingIdentityOrDetails() {
        assertThrows(NullPointerException.class, () -> TroubleTicket.reconstitute(null, TENANT, DETAILS,
                ACKNOWLEDGED, CREATED, CREATED, List.of(INITIAL), List.of()));
        assertThrows(NullPointerException.class, () -> TroubleTicket.reconstitute(id, null, DETAILS,
                ACKNOWLEDGED, CREATED, CREATED, List.of(INITIAL), List.of()));
        assertThrows(NullPointerException.class, () -> TroubleTicket.reconstitute(id, TENANT, null,
                ACKNOWLEDGED, CREATED, CREATED, List.of(INITIAL), List.of()));
    }

    @Test
    void rejectsMissingHistoryAndIllegalTransitions() {
        assertInvalidHistory(ACKNOWLEDGED, List.of());
        assertInvalidHistory(CLOSED, List.of(CLOSURE));
        assertInvalidHistory(ACKNOWLEDGED, List.of(INITIAL, INITIAL));
        assertInvalidHistory(CLOSED, List.of(INITIAL, CLOSURE, CLOSURE));
    }

    @Test
    void rejectsInconsistentStatusAndTimestamps() {
        assertInvalidHistory(CLOSED, List.of(INITIAL));
        assertInvalidHistory(ACKNOWLEDGED, List.of(new StatusChange(ACKNOWLEDGED, UPDATED, null)));
        assertInvalidHistory(CLOSED, List.of(INITIAL, new StatusChange(CLOSED, CREATED.minusSeconds(1), null)));
        assertInvalidHistory(CLOSED, List.of(INITIAL, new StatusChange(CLOSED, UPDATED.plusSeconds(1), null)));
    }

    private void assertInvalidHistory(TicketStatus status, List<StatusChange> history) {
        assertThrows(IllegalArgumentException.class, () -> TroubleTicket.reconstitute(
                id, TENANT, DETAILS, status, CREATED, UPDATED, history, List.of()));
    }

    @Test
    void rejectsDuplicateNoteIdsAndNotesOutsideTicketTimeline() {
        Note note = new Note(NoteId.generate(), "agent", "Confirmed", UPDATED);
        assertInvalidNotes(List.of(note, new Note(note.id(), "agent", "Another note", UPDATED)));
        assertInvalidNotes(List.of(new Note(NoteId.generate(), "agent", "Early", CREATED.minusSeconds(1))));
        assertInvalidNotes(List.of(new Note(NoteId.generate(), "agent", "Late", UPDATED.plusSeconds(1))));
    }

    private void assertInvalidNotes(List<Note> notes) {
        assertThrows(IllegalArgumentException.class, () -> TroubleTicket.reconstitute(
                id, TENANT, DETAILS, ACKNOWLEDGED, CREATED, UPDATED, List.of(INITIAL), notes));
    }

    @Test
    void noteIdentityDependsOnIdAndNotOnText() {
        Note note = new Note(NoteId.generate(), "agent", "Confirmed", UPDATED);
        Note sameId = new Note(note.id(), "agent", "Different text", UPDATED);
        assertEquals(note, sameId);
        assertEquals(note.hashCode(), sameId.hashCode());
        assertNotEquals(note, new Note(NoteId.generate(), "agent", "Confirmed", UPDATED));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t\n"})
    void rejectsMissingOrBlankNoteText(String text) {
        assertThrows(IllegalArgumentException.class, () -> new Note(NoteId.generate(), "agent", text, UPDATED));
    }

    @Test
    void requiresStatusAndChangeTimeButAllowsMissingReason() {
        assertNull(INITIAL.reason());
        assertThrows(NullPointerException.class, () -> new StatusChange(null, CREATED, null));
        assertThrows(NullPointerException.class, () -> new StatusChange(CLOSED, null, null));
    }
}
