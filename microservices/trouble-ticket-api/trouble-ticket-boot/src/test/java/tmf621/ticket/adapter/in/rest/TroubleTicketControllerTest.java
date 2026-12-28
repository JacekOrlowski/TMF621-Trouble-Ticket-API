package tmf621.ticket.adapter.in.rest;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import tmf621.ticket.application.port.in.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class TroubleTicketControllerTest {
    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withBean(TroubleTicketController.class)
            .withBean(CreateTroubleTicketUseCase.class, () -> mock(CreateTroubleTicketUseCase.class))
            .withBean(CloseTroubleTicketUseCase.class, () -> mock(CloseTroubleTicketUseCase.class))
            .withBean(AddTroubleTicketNoteUseCase.class, () -> mock(AddTroubleTicketNoteUseCase.class))
            .withBean(GetTroubleTicketUseCase.class, () -> mock(GetTroubleTicketUseCase.class))
            .withBean(ListTroubleTicketsUseCase.class, () -> mock(ListTroubleTicketsUseCase.class))
            .withBean(JwtTenantResolver.class)
            .withBean(TroubleTicketRequestMapper.class, () -> mock(TroubleTicketRequestMapper.class))
            .withBean(TroubleTicketResponseMapper.class, () -> mock(TroubleTicketResponseMapper.class));

    @ParameterizedTest
    @ValueSource(strings = {"http://localhost:8080/tmf-api/troubleTicket/v5/", "https://tickets.example"})
    void acceptsHttpAndHttpsBaseUrls(String url) {
        context.withPropertyValues("tmf.public-base-url=" + url).run(result ->
                assertThat(result).hasSingleBean(TroubleTicketController.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"http://bad host", "/relative", "ftp://example.com", "https://host/api?q=1",
            "http://host/#x", "http://host:0", "http://host:65536", "http://user@host"})
    void invalidPublicBaseUrlPreventsStartup(String url) {
        context.withPropertyValues("tmf.public-base-url=" + url).run(result -> {
            assertThat(result).hasFailed();
            assertThat(result.getStartupFailure()).hasStackTraceContaining("tmf.public-base-url");
        });
    }
}
