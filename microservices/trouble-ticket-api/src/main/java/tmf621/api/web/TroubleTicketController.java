package tmf621.api.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RestController;
import tmf621.api.contract.TroubleTicketApi;
import tmf621.api.model.*;
import tmf621.api.service.TroubleTicketService;

import java.util.List;
import java.util.UUID;

@RestController
public class TroubleTicketController implements TroubleTicketApi {
    private final TroubleTicketService service;

    public TroubleTicketController(TroubleTicketService service) {
        this.service = service;
    }

    @Override
    public ResponseEntity<TroubleTicket> createTroubleTicket(TroubleTicketCreate request) {
        TroubleTicket ticket = service.create(tenantId(), request);
        return ResponseEntity.created(ticket.getHref()).body(ticket);
    }

    @Override
    public ResponseEntity<List<TroubleTicket>> listTroubleTickets() {
        return ResponseEntity.ok(service.list(tenantId()));
    }

    @Override
    public ResponseEntity<TroubleTicket> retrieveTroubleTicket(UUID id) {
        return ResponseEntity.ok(service.retrieve(tenantId(), id));
    }

    @Override
    public ResponseEntity<TroubleTicket> closeTroubleTicket(UUID id, TroubleTicketClose request) {
        return ResponseEntity.ok(service.close(tenantId(), id, request.getStatusChangeReason()));
    }

    @Override
    public ResponseEntity<Note> addTroubleTicketNote(UUID id, NoteCreate request) {
        Note note = service.addNote(tenantId(), id, principal().getSubject(), request.getText());
        return ResponseEntity.status(HttpStatus.CREATED).body(note);
    }

    private String tenantId() {
        String tenant = principal().getClaimAsString("tenant_id");
        if (!StringUtils.hasText(tenant)) {
            throw new AccessDeniedException("Missing tenant_id");
        }
        return tenant;
    }

    private Jwt principal() {
        return (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
