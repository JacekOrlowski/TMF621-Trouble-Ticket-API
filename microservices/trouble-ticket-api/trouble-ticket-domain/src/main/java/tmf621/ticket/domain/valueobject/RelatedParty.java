package tmf621.ticket.domain.valueobject;

import java.util.Objects;

public record RelatedParty(String role, ResourceRef partyOrPartyRole) {
    public RelatedParty {
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(partyOrPartyRole, "partyOrPartyRole");
    }
}
