package tmf621.ticket.application.port.in;

import tmf621.ticket.application.command.CloseTroubleTicketCommand;
import tmf621.ticket.application.result.TroubleTicketResult;

public interface CloseTroubleTicketUseCase {
    TroubleTicketResult close(CloseTroubleTicketCommand command);
}
