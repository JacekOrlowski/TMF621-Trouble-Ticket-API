package tmf621.ticket.configuration.transaction;

import org.springframework.transaction.annotation.Transactional;
import tmf621.ticket.application.port.in.GetTroubleTicketUseCase;
import tmf621.ticket.application.port.in.ListTroubleTicketsUseCase;
import tmf621.ticket.application.query.GetTroubleTicketQuery;
import tmf621.ticket.application.query.ListTroubleTicketsQuery;
import tmf621.ticket.application.result.TroubleTicketResult;
import tmf621.ticket.application.service.TroubleTicketQueryService;

import java.util.List;

@Transactional(readOnly = true)
public class TransactionalTroubleTicketQueries implements GetTroubleTicketUseCase, ListTroubleTicketsUseCase {
    private final TroubleTicketQueryService delegate;

    public TransactionalTroubleTicketQueries(TroubleTicketQueryService delegate) {
        this.delegate = delegate;
    }

    @Override
    public TroubleTicketResult get(GetTroubleTicketQuery query) {
        return delegate.get(query);
    }

    @Override
    public List<TroubleTicketResult> list(ListTroubleTicketsQuery query) {
        return delegate.list(query);
    }
}
