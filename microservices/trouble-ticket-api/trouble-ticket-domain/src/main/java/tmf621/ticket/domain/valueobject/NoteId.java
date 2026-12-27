package tmf621.ticket.domain.valueobject;

import java.util.Objects;
import java.util.UUID;

public record NoteId(UUID value) {
    public NoteId {
        Objects.requireNonNull(value, "value");
    }

    public static NoteId generate() {
        return new NoteId(UUID.randomUUID());
    }
}
