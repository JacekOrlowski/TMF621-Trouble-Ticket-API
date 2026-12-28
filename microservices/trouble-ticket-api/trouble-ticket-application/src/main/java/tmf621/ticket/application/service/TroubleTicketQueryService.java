package tmf621.ticket.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tmf621.ticket.application.exception.TroubleTicketNotFoundException;
import tmf621.ticket.application.port.in.GetTroubleTicketUseCase;
import tmf621.ticket.application.port.in.ListTroubleTicketsUseCase;
import tmf621.ticket.application.port.out.TroubleTicketRepository;
import tmf621.ticket.application.query.GetTroubleTicketQuery;
import tmf621.ticket.application.query.ListTroubleTicketsQuery;
import tmf621.ticket.application.result.TroubleTicketResult;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TroubleTicketQueryService implements GetTroubleTicketUseCase, ListTroubleTicketsUseCase {
    private final TroubleTicketRepository repository;

    public TroubleTicketQueryService(TroubleTicketRepository repository) {
        this.repository = repository;
    }

    @Override
    public TroubleTicketResult get(GetTroubleTicketQuery query) {
        return repository.findByIdAndTenantId(query.ticketId(), query.tenantId())
                .map(TroubleTicketResult::from)
                .orElseThrow(TroubleTicketNotFoundException::new);
    }

    @Override
    public List<TroubleTicketResult> list(ListTroubleTicketsQuery query) {
        return repository.findAllByTenantId(query.tenantId()).stream()
                .map(TroubleTicketResult::from)
                .toList();
    }
}
