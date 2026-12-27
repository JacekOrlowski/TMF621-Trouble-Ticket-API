package tmf621.ticket.adapter.out.persistence.entity;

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
