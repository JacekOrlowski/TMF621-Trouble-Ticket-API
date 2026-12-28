package tmf621.ticket.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tmf621.ticket.application.command.AddTroubleTicketNoteCommand;
import tmf621.ticket.application.command.CloseTroubleTicketCommand;
import tmf621.ticket.application.command.CreateTroubleTicketCommand;
import tmf621.ticket.application.exception.TroubleTicketNotFoundException;
import tmf621.ticket.application.port.in.AddTroubleTicketNoteUseCase;
import tmf621.ticket.application.port.in.CloseTroubleTicketUseCase;
import tmf621.ticket.application.port.in.CreateTroubleTicketUseCase;
import tmf621.ticket.application.port.out.DomainEventPublisher;
import tmf621.ticket.application.port.out.TroubleTicketRepository;
import tmf621.ticket.application.result.NoteResult;
import tmf621.ticket.application.result.TroubleTicketResult;
import tmf621.ticket.domain.model.Note;
import tmf621.ticket.domain.model.TroubleTicket;
import tmf621.ticket.domain.valueobject.TenantId;
import tmf621.ticket.domain.valueobject.TroubleTicketId;

import java.time.Clock;

@Service
@Transactional
public class TroubleTicketCommandService implements CreateTroubleTicketUseCase,
        CloseTroubleTicketUseCase, AddTroubleTicketNoteUseCase {

    private final TroubleTicketRepository repository;
    private final DomainEventPublisher eventPublisher;
    private final Clock clock;

    public TroubleTicketCommandService(TroubleTicketRepository repository, DomainEventPublisher eventPublisher,
                                       Clock clock) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Override
    public TroubleTicketResult create(CreateTroubleTicketCommand command) {
        TroubleTicket ticket = TroubleTicket.create(command.tenantId(), command.details(), clock.instant());
        saveAndPublish(ticket);
        return TroubleTicketResult.from(ticket);
    }

    @Override
    public TroubleTicketResult close(CloseTroubleTicketCommand command) {
        TroubleTicket ticket = requireTicket(command.ticketId(), command.tenantId());
        if (ticket.close(command.reason(), clock.instant())) {
            saveAndPublish(ticket);
        }
        return TroubleTicketResult.from(ticket);
    }

    @Override
    public NoteResult addNote(AddTroubleTicketNoteCommand command) {
        TroubleTicket ticket = requireTicket(command.ticketId(), command.tenantId());
        Note note = ticket.addNote(command.author(), command.text(), clock.instant());
        saveAndPublish(ticket);
        return NoteResult.from(note);
    }

    private TroubleTicket requireTicket(TroubleTicketId id, TenantId tenantId) {
        return repository.findByIdAndTenantId(id, tenantId).orElseThrow(TroubleTicketNotFoundException::new);
    }

    private void saveAndPublish(TroubleTicket ticket) {
        repository.save(ticket);
        ticket.domainEvents().forEach(eventPublisher::publish);
        ticket.clearDomainEvents();
    }
}
