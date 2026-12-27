package tmf621.ticket.adapter.out.event.spring;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tmf621.ticket.domain.event.DomainEvent;

@Component
public class TroubleTicketEventListener {
    private static final Logger log = LoggerFactory.getLogger(TroubleTicketEventListener.class);

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handle(DomainEvent event) {
        log.info("Committed {} eventId={}", event.getClass().getSimpleName(), event.eventId());
    }
}
