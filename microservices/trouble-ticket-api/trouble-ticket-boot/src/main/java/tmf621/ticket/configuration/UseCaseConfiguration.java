package tmf621.ticket.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tmf621.ticket.application.port.out.DomainEventPublisher;
import tmf621.ticket.application.port.out.TroubleTicketRepository;
import tmf621.ticket.application.service.TroubleTicketCommandService;
import tmf621.ticket.application.service.TroubleTicketQueryService;
import tmf621.ticket.configuration.transaction.TransactionalTroubleTicketCommands;
import tmf621.ticket.configuration.transaction.TransactionalTroubleTicketQueries;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
class UseCaseConfiguration {
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    TransactionalTroubleTicketCommands ticketCommands(TroubleTicketRepository repository,
                                                       DomainEventPublisher publisher, Clock clock) {
        var commands = new TroubleTicketCommandService(repository, publisher, clock);
        return new TransactionalTroubleTicketCommands(commands);
    }

    @Bean
    TransactionalTroubleTicketQueries ticketQueries(TroubleTicketRepository repository) {
        return new TransactionalTroubleTicketQueries(new TroubleTicketQueryService(repository));
    }
}
