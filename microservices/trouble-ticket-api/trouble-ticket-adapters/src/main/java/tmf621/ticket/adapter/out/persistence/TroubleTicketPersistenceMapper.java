package tmf621.ticket.adapter.out.persistence;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import tmf621.ticket.adapter.out.persistence.entity.NoteEntity;
import tmf621.ticket.adapter.out.persistence.entity.StatusChangeEntity;
import tmf621.ticket.adapter.out.persistence.entity.TroubleTicketEntity;
import tmf621.ticket.domain.model.Note;
import tmf621.ticket.domain.model.StatusChange;
import tmf621.ticket.domain.model.TroubleTicket;
import tmf621.ticket.domain.valueobject.*;

import java.time.ZoneOffset;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
interface TroubleTicketPersistenceMapper {
    @Mapping(target = "description", source = "description.value")
    @Mapping(target = "relatedEntity", source = "relatedEntities")
    @Mapping(target = "relatedParty", source = "relatedParties")
    @Mapping(target = "externalIdentifier", source = "externalIdentifiers")
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "tenantId", ignore = true)
    @Mapping(target = "creationDate", ignore = true)
    @Mapping(target = "lastUpdate", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "statusChangeHistory", ignore = true)
    @Mapping(target = "note", ignore = true)
    TroubleTicketEntity mapDetails(TicketDetails details);

    @Mapping(target = "relatedEntities", source = "relatedEntity")
    @Mapping(target = "relatedParties", source = "relatedParty")
    @Mapping(target = "externalIdentifiers", source = "externalIdentifier")
    TicketDetails readDetails(TroubleTicketEntity entity);

    default TicketDescription description(String value) {
        return new TicketDescription(value);
    }

    default TroubleTicket toDomain(TroubleTicketEntity entity) {
        var history = entity.getStatusChangeHistory().stream()
                .map(change -> new StatusChange(change.status(), change.statusChangeDate().toInstant(),
                        change.statusChangeReason()))
                .toList();
        var notes = entity.getNote().stream()
                .map(note -> new Note(new NoteId(note.id()), note.author(), note.text(), note.date().toInstant()))
                .toList();
        return TroubleTicket.reconstitute(new TroubleTicketId(entity.getId()), new TenantId(entity.getTenantId()),
                readDetails(entity), entity.getStatus(), entity.getCreationDate().toInstant(),
                entity.getLastUpdate().toInstant(), history, notes);
    }

    default TroubleTicketEntity newEntity(TroubleTicket ticket) {
        var entity = mapDetails(ticket.details());
        entity.setId(ticket.id().value());
        entity.setTenantId(ticket.tenantId().value());
        entity.setCreationDate(ticket.creationDate().atOffset(ZoneOffset.UTC));
        return entity;
    }

    // Keep the managed version and Hibernate collection wrappers. Both lists are append-only.
    default void updateState(TroubleTicket ticket, TroubleTicketEntity entity) {
        entity.setStatus(ticket.status());
        entity.setLastUpdate(ticket.lastUpdate().atOffset(ZoneOffset.UTC));
        var history = ticket.statusChangeHistory();
        for (int i = entity.getStatusChangeHistory().size(); i < history.size(); i++) {
            var change = history.get(i);
            entity.getStatusChangeHistory().add(new StatusChangeEntity(change.status(),
                    change.changedAt().atOffset(ZoneOffset.UTC), change.reason()));
        }
        var notes = ticket.notes();
        for (int i = entity.getNote().size(); i < notes.size(); i++) {
            Note note = notes.get(i);
            entity.getNote().add(new NoteEntity(note.id().value(), note.author(),
                    note.date().atOffset(ZoneOffset.UTC), note.text()));
        }
    }
}
