package tmf621.ticket.application.result;

import tmf621.ticket.domain.model.StatusChange;
import tmf621.ticket.domain.model.TicketStatus;
import tmf621.ticket.domain.model.TroubleTicket;
import tmf621.ticket.domain.valueobject.TicketDetails;
import tmf621.ticket.domain.valueobject.TroubleTicketId;

import java.time.Instant;
import java.util.List;

public record TroubleTicketResult(
        TroubleTicketId id,
        TicketDetails details,
        TicketStatus status,
        Instant creationDate,
        Instant lastUpdate,
        List<StatusChange> statusChangeHistory,
        List<NoteResult> notes
) {
    public TroubleTicketResult {
        statusChangeHistory = List.copyOf(statusChangeHistory);
        notes = List.copyOf(notes);
    }

    public static TroubleTicketResult from(TroubleTicket ticket) {
        return new TroubleTicketResult(ticket.id(), ticket.details(), ticket.status(), ticket.creationDate(),
                ticket.lastUpdate(), ticket.statusChangeHistory(), ticket.notes().stream().map(NoteResult::from).toList());
    }

    public Instant statusChangeDate() {
        return statusChangeHistory.getLast().changedAt();
    }

    public String statusChangeReason() {
        return statusChangeHistory.getLast().reason();
    }
}
