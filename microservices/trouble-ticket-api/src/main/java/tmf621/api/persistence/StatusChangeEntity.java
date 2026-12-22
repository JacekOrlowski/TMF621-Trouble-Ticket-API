package tmf621.api.persistence;

import jakarta.persistence.*;

import java.time.OffsetDateTime;

@Embeddable
public record StatusChangeEntity(
        @Enumerated(EnumType.STRING) TicketStatus status,
        OffsetDateTime statusChangeDate,
        @Column(length = 1000) String statusChangeReason
) {}
