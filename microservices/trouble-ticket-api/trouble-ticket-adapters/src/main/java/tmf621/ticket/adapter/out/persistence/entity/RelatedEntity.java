package tmf621.ticket.adapter.out.persistence.entity;

import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;

@Embeddable
public record RelatedEntity(String role, @Embedded ResourceRefEntity entity) {}
