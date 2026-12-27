package tmf621.api.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tmf621.api.model.Note;
import tmf621.api.model.TroubleTicket;
import tmf621.api.model.TroubleTicketCreate;
import tmf621.api.persistence.*;
import tmf621.api.repository.TroubleTicketRepository;
import tmf621.ticket.application.exception.TroubleTicketNotFoundException;
import tmf621.ticket.domain.model.TicketStatus;

import java.net.URI;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class TroubleTicketService {
    private final TroubleTicketRepository repository;
    private final TroubleTicketMapper mapper;
    private final String baseUrl;

    public TroubleTicketService(TroubleTicketRepository repository, TroubleTicketMapper mapper,
                                @Value("${tmf.public-base-url}") String baseUrl) {
        this.repository = repository;
        this.mapper = mapper;
        this.baseUrl = baseUrl;
    }

    @Transactional
    public TroubleTicket create(String tenantId, TroubleTicketCreate request) {
        TroubleTicketEntity ticket = mapper.toEntity(request, tenantId);
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        ticket.setCreationDate(now);
        changeStatus(ticket, TicketStatus.ACKNOWLEDGED, now, null);
        return toApi(repository.save(ticket));
    }

    public List<TroubleTicket> list(String tenantId) {
        return repository.findAllByTenantIdOrderByCreationDateDesc(tenantId)
                .stream().map(this::toApi).toList();
    }

    public TroubleTicket retrieve(String tenantId, UUID id) {
        return toApi(requireTicket(tenantId, id));
    }

    @Transactional
    public TroubleTicket close(String tenantId, UUID id, String reason) {
        TroubleTicketEntity ticket = requireTicket(tenantId, id);
        if (ticket.getStatus() != TicketStatus.CLOSED) {
            changeStatus(ticket, TicketStatus.CLOSED, OffsetDateTime.now(ZoneOffset.UTC), reason);
        }
        return toApi(ticket);
    }

    @Transactional
    public Note addNote(String tenantId, UUID id, String author, String text) {
        TroubleTicketEntity ticket = requireTicket(tenantId, id);
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        NoteEntity note = new NoteEntity(UUID.randomUUID(), author, now, text);
        ticket.getNote().add(note);
        ticket.setLastUpdate(now);
        return mapper.toApi(note);
    }

    private void changeStatus(TroubleTicketEntity ticket, TicketStatus status, OffsetDateTime now, String reason) {
        ticket.setStatus(status);
        ticket.setLastUpdate(now);
        ticket.getStatusChangeHistory().add(new StatusChangeEntity(status, now, reason));
    }

    private TroubleTicketEntity requireTicket(String tenantId, UUID id) {
        return repository.findByIdAndTenantId(id, tenantId).orElseThrow(TroubleTicketNotFoundException::new);
    }

    private TroubleTicket toApi(TroubleTicketEntity ticket) {
        TroubleTicket result = mapper.toApi(ticket, ticket.getStatusChangeHistory().getLast());
        result.setHref(URI.create(baseUrl + "/troubleTicket/" + ticket.getId()));
        return result;
    }
}
