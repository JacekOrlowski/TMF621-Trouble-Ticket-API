package tmf621.ticket.application.port.in;

import tmf621.ticket.application.query.GetTroubleTicketQuery;
import tmf621.ticket.application.result.TroubleTicketResult;

public interface GetTroubleTicketUseCase {
    TroubleTicketResult get(GetTroubleTicketQuery query);
}
