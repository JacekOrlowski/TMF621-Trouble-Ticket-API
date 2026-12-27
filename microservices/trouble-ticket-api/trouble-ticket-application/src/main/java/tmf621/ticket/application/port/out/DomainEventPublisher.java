package tmf621.ticket.application.port.out;

import tmf621.ticket.domain.event.DomainEvent;

public interface DomainEventPublisher {
    void publish(DomainEvent event);
}
