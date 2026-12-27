package tmf621.api.service;

import org.mapstruct.Mapper;
import org.mapstruct.NullValueCheckStrategy;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import tmf621.api.model.Note;
import tmf621.api.model.TroubleTicket;
import tmf621.api.model.TroubleTicketCreate;
import tmf621.api.persistence.NoteEntity;
import tmf621.api.persistence.StatusChangeEntity;
import tmf621.api.persistence.TroubleTicketEntity;

@Mapper(componentModel = "spring", nullValueCheckStrategy = NullValueCheckStrategy.ALWAYS,
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TroubleTicketMapper {
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "creationDate", ignore = true)
    @Mapping(target = "lastUpdate", ignore = true)
    @Mapping(target = "statusChangeHistory", ignore = true)
    @Mapping(target = "note", ignore = true)
    TroubleTicketEntity toEntity(TroubleTicketCreate request, String tenantId);

    @Mapping(target = "status", source = "ticket.status")
    @Mapping(target = "statusChangeDate", source = "latest.statusChangeDate")
    @Mapping(target = "statusChangeReason", source = "latest.statusChangeReason")
    @Mapping(target = "href", ignore = true)
    TroubleTicket toApi(TroubleTicketEntity ticket, StatusChangeEntity latest);

    Note toApi(NoteEntity note);
}
