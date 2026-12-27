package tmf621.ticket.domain.model;

import java.time.Instant;
import java.util.Objects;

public record StatusChange(TicketStatus status, Instant changedAt, String reason) {
    public StatusChange {
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(changedAt, "changedAt");
    }
}
