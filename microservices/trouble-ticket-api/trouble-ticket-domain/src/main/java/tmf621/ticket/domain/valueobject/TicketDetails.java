package tmf621.ticket.domain.valueobject;

import java.util.List;
import java.util.Objects;

public record TicketDetails(
        String atType,
        String name,
        TicketDescription description,
        String severity,
        String ticketType,
        String priority,
        List<ExternalIdentifier> externalIdentifiers,
        List<RelatedEntity> relatedEntities,
        List<RelatedParty> relatedParties
) {
    public TicketDetails {
        Objects.requireNonNull(description, "description");
        if (severity == null || severity.isBlank()) {
            throw new IllegalArgumentException("Severity is required");
        }
        if (ticketType == null || ticketType.isBlank()) {
            throw new IllegalArgumentException("Ticket type is required");
        }
        externalIdentifiers = List.copyOf(externalIdentifiers);
        relatedEntities = List.copyOf(relatedEntities);
        relatedParties = List.copyOf(relatedParties);
    }
}
