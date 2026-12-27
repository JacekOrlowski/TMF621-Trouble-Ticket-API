package tmf621.ticket.application.port.in;

import tmf621.ticket.application.query.ListTroubleTicketsQuery;
import tmf621.ticket.application.result.TroubleTicketResult;

import java.util.List;

public interface ListTroubleTicketsUseCase {
    List<TroubleTicketResult> list(ListTroubleTicketsQuery query);
}
