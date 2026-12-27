package tmf621.ticket.adapter.in.rest;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import tmf621.api.model.Note;
import tmf621.api.model.StatusChange;
import tmf621.api.model.TroubleTicket;
import tmf621.ticket.application.result.NoteResult;
import tmf621.ticket.application.result.TroubleTicketResult;

import java.net.URI;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
interface TroubleTicketResponseMapper {
    @Mapping(target = ".", source = "result.details")
    @Mapping(target = "id", source = "result.id.value")
    @Mapping(target = "description", source = "result.details.description.value")
    @Mapping(target = "relatedEntity", source = "result.details.relatedEntities")
    @Mapping(target = "relatedParty", source = "result.details.relatedParties")
    @Mapping(target = "externalIdentifier", source = "result.details.externalIdentifiers")
    @Mapping(target = "note", source = "result.notes")
    @Mapping(target = "statusChangeReason", expression = "java(result.statusChangeReason())")
    @Mapping(target = "statusChangeDate", expression = "java(utc(result.statusChangeDate()))")
    TroubleTicket toResponse(TroubleTicketResult result, URI href);

    @Mapping(target = "id", source = "id.value")
    Note toResponse(NoteResult note);

    @Mapping(target = "statusChangeDate", source = "changedAt")
    @Mapping(target = "statusChangeReason", source = "reason")
    StatusChange toResponse(tmf621.ticket.domain.model.StatusChange change);

    default OffsetDateTime utc(Instant time) {
        return time.atOffset(ZoneOffset.UTC);
    }
}
