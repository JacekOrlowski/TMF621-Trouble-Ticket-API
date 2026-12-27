package tmf621.api.persistence;

import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;

@Embeddable
public record RelatedPartyEntity(String role, @Embedded ResourceRefEntity partyOrPartyRole) {}
