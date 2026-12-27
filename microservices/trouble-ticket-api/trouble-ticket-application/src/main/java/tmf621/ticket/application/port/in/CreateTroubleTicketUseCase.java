package tmf621.ticket.application.port.in;

import tmf621.ticket.application.command.CreateTroubleTicketCommand;
import tmf621.ticket.application.result.TroubleTicketResult;

public interface CreateTroubleTicketUseCase {
    TroubleTicketResult create(CreateTroubleTicketCommand command);
}
