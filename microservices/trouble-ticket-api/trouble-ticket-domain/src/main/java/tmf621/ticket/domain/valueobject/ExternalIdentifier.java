package tmf621.ticket.domain.valueobject;

import java.util.Objects;

public record ExternalIdentifier(String id, String owner, String externalIdentifierType) {
    public ExternalIdentifier {
        Objects.requireNonNull(id, "id");
    }
}
