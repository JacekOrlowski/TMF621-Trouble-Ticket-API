package tmf621.ticket.application.command;

import tmf621.ticket.domain.valueobject.TenantId;
import tmf621.ticket.domain.valueobject.TroubleTicketId;

import java.util.Objects;

public record AddTroubleTicketNoteCommand(TenantId tenantId, TroubleTicketId ticketId, String author, String text) {
    public AddTroubleTicketNoteCommand {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(ticketId, "ticketId");
    }
}
