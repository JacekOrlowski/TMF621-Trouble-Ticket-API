package tmf621.ticket.adapter.out.event.spring;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import tmf621.ticket.application.port.out.DomainEventPublisher;
import tmf621.ticket.domain.event.DomainEvent;

@Component
class SpringDomainEventPublisher implements DomainEventPublisher {
    private final ApplicationEventPublisher publisher;

    SpringDomainEventPublisher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publish(DomainEvent event) {
        publisher.publishEvent(event);
    }
}
