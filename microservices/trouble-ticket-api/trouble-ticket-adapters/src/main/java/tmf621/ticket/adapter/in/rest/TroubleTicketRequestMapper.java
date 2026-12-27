package tmf621.ticket.adapter.in.rest;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;
import tmf621.api.model.TroubleTicketCreate;
import tmf621.ticket.domain.valueobject.TicketDescription;
import tmf621.ticket.domain.valueobject.TicketDetails;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
interface TroubleTicketRequestMapper {
    @Mapping(target = "relatedEntities", source = "relatedEntity", defaultExpression = "java(java.util.List.of())")
    @Mapping(target = "relatedParties", source = "relatedParty", defaultExpression = "java(java.util.List.of())")
    @Mapping(target = "externalIdentifiers", source = "externalIdentifier", defaultExpression = "java(java.util.List.of())")
    TicketDetails toDetails(TroubleTicketCreate request);

    default TicketDescription description(String value) {
        return new TicketDescription(value);
    }
}
