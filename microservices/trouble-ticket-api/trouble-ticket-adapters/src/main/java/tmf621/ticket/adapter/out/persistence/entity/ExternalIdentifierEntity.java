package tmf621.ticket.adapter.out.persistence.entity;

import jakarta.persistence.Embeddable;

@Embeddable
public record ExternalIdentifierEntity(String id, String owner, String externalIdentifierType) {}
