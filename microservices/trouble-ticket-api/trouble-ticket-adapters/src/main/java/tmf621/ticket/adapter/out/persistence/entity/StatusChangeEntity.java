package tmf621.ticket.adapter.out.persistence.entity;

import jakarta.persistence.*;
import tmf621.ticket.domain.model.TicketStatus;

import java.time.OffsetDateTime;

@Embeddable
public record StatusChangeEntity(
        @Enumerated(EnumType.STRING) TicketStatus status,
        OffsetDateTime statusChangeDate,
        @Column(length = 1000) String statusChangeReason
) {}
