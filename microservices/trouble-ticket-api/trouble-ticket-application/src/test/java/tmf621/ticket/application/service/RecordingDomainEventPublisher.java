package tmf621.ticket.application.service;

import tmf621.ticket.application.port.out.DomainEventPublisher;
import tmf621.ticket.domain.event.DomainEvent;

import java.util.ArrayList;
import java.util.List;

final class RecordingDomainEventPublisher implements DomainEventPublisher {
    private final List<DomainEvent> events = new ArrayList<>();

    @Override
    public void publish(DomainEvent event) {
        events.add(event);
    }

    List<DomainEvent> events() {
        return List.copyOf(events);
    }
}
