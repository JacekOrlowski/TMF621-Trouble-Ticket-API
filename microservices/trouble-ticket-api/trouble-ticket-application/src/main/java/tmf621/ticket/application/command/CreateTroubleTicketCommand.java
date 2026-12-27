package tmf621.ticket.application.command;

import tmf621.ticket.domain.valueobject.TenantId;
import tmf621.ticket.domain.valueobject.TicketDetails;

import java.util.Objects;

public record CreateTroubleTicketCommand(TenantId tenantId, TicketDetails details) {
    public CreateTroubleTicketCommand {
        Objects.requireNonNull(tenantId, "tenantId");
        Objects.requireNonNull(details, "details");
    }
}
