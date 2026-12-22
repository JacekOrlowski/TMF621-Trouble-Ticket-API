package tmf621.api.persistence;

import jakarta.persistence.Embeddable;

@Embeddable
public record ExternalIdentifierEntity(String id, String owner, String externalIdentifierType) {}
