package tmf621.ticket.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record TroubleTicketId(UUID value) {
    public TroubleTicketId {
        Objects.requireNonNull(value, "value");
    }

    public static TroubleTicketId generate() {
        return new TroubleTicketId(UUID.randomUUID());
    }
}
