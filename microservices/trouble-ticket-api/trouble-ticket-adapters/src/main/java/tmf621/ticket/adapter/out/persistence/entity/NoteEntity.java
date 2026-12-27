package tmf621.ticket.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.OffsetDateTime;
import java.util.UUID;

@Embeddable
public record NoteEntity(
        UUID id,
        String author,
        @Column(name = "created_at") OffsetDateTime date,
        @Column(length = 4000, nullable = false) String text
) {}
