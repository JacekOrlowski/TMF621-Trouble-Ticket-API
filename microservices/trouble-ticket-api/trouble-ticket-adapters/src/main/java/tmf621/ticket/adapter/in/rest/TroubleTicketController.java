package tmf621.ticket.adapter.in.rest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import tmf621.api.contract.TroubleTicketApi;
import tmf621.api.model.*;
import tmf621.ticket.application.command.AddTroubleTicketNoteCommand;
import tmf621.ticket.application.command.CloseTroubleTicketCommand;
import tmf621.ticket.application.command.CreateTroubleTicketCommand;
import tmf621.ticket.application.port.in.*;
import tmf621.ticket.application.query.GetTroubleTicketQuery;
import tmf621.ticket.application.query.ListTroubleTicketsQuery;
import tmf621.ticket.application.result.TroubleTicketResult;
import tmf621.ticket.domain.valueobject.TroubleTicketId;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
public class TroubleTicketController implements TroubleTicketApi {
    private final CreateTroubleTicketUseCase createTicket;
    private final CloseTroubleTicketUseCase closeTicket;
    private final AddTroubleTicketNoteUseCase addTicketNote;
    private final GetTroubleTicketUseCase getTicket;
    private final ListTroubleTicketsUseCase listTickets;
    private final JwtTenantResolver caller;
    private final TroubleTicketRequestMapper requests;
    private final TroubleTicketResponseMapper responses;
    private final String baseUrl;

    public TroubleTicketController(CreateTroubleTicketUseCase createTicket, CloseTroubleTicketUseCase closeTicket,
                                   AddTroubleTicketNoteUseCase addTicketNote, GetTroubleTicketUseCase getTicket,
                                   ListTroubleTicketsUseCase listTickets, JwtTenantResolver caller,
                                   TroubleTicketRequestMapper requests, TroubleTicketResponseMapper responses,
                                   @Value("${tmf.public-base-url}") String baseUrl) {
        this.createTicket = createTicket;
        this.closeTicket = closeTicket;
        this.addTicketNote = addTicketNote;
        this.getTicket = getTicket;
        this.listTickets = listTickets;
        this.caller = caller;
        this.requests = requests;
        this.responses = responses;
        this.baseUrl = baseUrl;
    }

    @Override
    public ResponseEntity<TroubleTicket> createTroubleTicket(TroubleTicketCreate request) {
        var command = new CreateTroubleTicketCommand(caller.tenantId(), requests.toDetails(request));
        TroubleTicket ticket = toResponse(createTicket.create(command));
        return ResponseEntity.created(ticket.getHref()).body(ticket);
    }

    @Override
    public ResponseEntity<List<TroubleTicket>> listTroubleTickets() {
        var query = new ListTroubleTicketsQuery(caller.tenantId());
        return ResponseEntity.ok(listTickets.list(query).stream().map(this::toResponse).toList());
    }

    @Override
    public ResponseEntity<TroubleTicket> retrieveTroubleTicket(UUID id) {
        var query = new GetTroubleTicketQuery(caller.tenantId(), new TroubleTicketId(id));
        return ResponseEntity.ok(toResponse(getTicket.get(query)));
    }

    @Override
    public ResponseEntity<TroubleTicket> closeTroubleTicket(UUID id, TroubleTicketClose request) {
        var command = new CloseTroubleTicketCommand(caller.tenantId(), new TroubleTicketId(id),
                request.getStatusChangeReason());
        return ResponseEntity.ok(toResponse(closeTicket.close(command)));
    }

    @Override
    public ResponseEntity<Note> addTroubleTicketNote(UUID id, NoteCreate request) {
        var command = new AddTroubleTicketNoteCommand(caller.tenantId(), new TroubleTicketId(id),
                caller.subject(), request.getText());
        return ResponseEntity.status(HttpStatus.CREATED).body(responses.toResponse(addTicketNote.addNote(command)));
    }

    private TroubleTicket toResponse(TroubleTicketResult result) {
        return responses.toResponse(result, URI.create(baseUrl + "/troubleTicket/" + result.id().value()));
    }
}
