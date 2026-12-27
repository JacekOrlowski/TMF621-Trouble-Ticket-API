package tmf621.ticket.configuration.transaction;

import org.springframework.transaction.annotation.Transactional;
import tmf621.ticket.application.command.AddTroubleTicketNoteCommand;
import tmf621.ticket.application.command.CloseTroubleTicketCommand;
import tmf621.ticket.application.command.CreateTroubleTicketCommand;
import tmf621.ticket.application.port.in.AddTroubleTicketNoteUseCase;
import tmf621.ticket.application.port.in.CloseTroubleTicketUseCase;
import tmf621.ticket.application.port.in.CreateTroubleTicketUseCase;
import tmf621.ticket.application.result.NoteResult;
import tmf621.ticket.application.result.TroubleTicketResult;
import tmf621.ticket.application.service.TroubleTicketCommandService;

@Transactional
public class TransactionalTroubleTicketCommands implements CreateTroubleTicketUseCase,
        CloseTroubleTicketUseCase, AddTroubleTicketNoteUseCase {
    private final TroubleTicketCommandService delegate;

    public TransactionalTroubleTicketCommands(TroubleTicketCommandService delegate) {
        this.delegate = delegate;
    }

    @Override
    public TroubleTicketResult create(CreateTroubleTicketCommand command) {
        return delegate.create(command);
    }

    @Override
    public TroubleTicketResult close(CloseTroubleTicketCommand command) {
        return delegate.close(command);
    }

    @Override
    public NoteResult addNote(AddTroubleTicketNoteCommand command) {
        return delegate.addNote(command);
    }
}
