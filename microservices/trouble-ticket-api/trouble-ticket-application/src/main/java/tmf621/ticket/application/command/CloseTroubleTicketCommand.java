package tmf621.ticket.application.command;

import tmf621.ticket.domain.valueobject.TenantId;
import tmf621.ticket.domain.valueobject.TroubleTicketId;

import java.util.Objects;

public record CloseTroubleTicketCommand(TenantId tenantId, TroubleTicketId ticketId, String reason) {
    public CloseTroubleTicketCommand {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(ticketId, "ticketId");
    }
}
