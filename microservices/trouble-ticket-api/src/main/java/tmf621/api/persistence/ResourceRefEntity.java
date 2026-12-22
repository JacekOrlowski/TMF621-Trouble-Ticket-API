package tmf621.api.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record ResourceRefEntity(
        String id,
        @Column(length = 1024) String href,
        String name,
        String atType,
        String atReferredType
) {}
