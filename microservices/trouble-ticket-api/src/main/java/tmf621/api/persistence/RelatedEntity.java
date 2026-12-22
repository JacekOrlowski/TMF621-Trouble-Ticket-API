package tmf621.api.persistence;

import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;

@Embeddable
public record RelatedEntity(String role, @Embedded ResourceRefEntity entity) {}
