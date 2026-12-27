package tmf621.ticket.application.port.in;

import tmf621.ticket.application.command.AddTroubleTicketNoteCommand;
import tmf621.ticket.application.result.NoteResult;

public interface AddTroubleTicketNoteUseCase {
    NoteResult addNote(AddTroubleTicketNoteCommand command);
}
