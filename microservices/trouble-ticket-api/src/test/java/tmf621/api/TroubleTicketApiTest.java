package tmf621.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.hamcrest.Matchers.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class TroubleTicketApiTest {
    private static final String PATH = "/tmf-api/troubleTicket/v5/troubleTicket";
    private static final String REQUEST = """
            {
              "description":"No internet connection", "severity":"Major", "ticketType":"Incident",
              "priority":"High", "externalIdentifier":[{"id":"INC-42","owner":"CRM"}],
              "relatedEntity":[{"role":"affectedService","entity":{"id":"S1","@referredType":"Service"}}],
              "relatedParty":[{"role":"customer","partyOrPartyRole":{"id":"P1","@type":"PartyRef"}}]
            }
            """;

    @Container
    static final PostgreSQLContainer<?> DATABASE = new PostgreSQLContainer<>("postgres:16");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", DATABASE::getJdbcUrl);
        registry.add("spring.datasource.username", DATABASE::getUsername);
        registry.add("spring.datasource.password", DATABASE::getPassword);
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private RequestPostProcessor client(String tenant) {
        return jwt().jwt(token -> token.subject("ticket-client").claim("tenant_id", tenant)
                .claim("scope", "tickets.read tickets.write"));
    }

    private String createTicket(String tenant) throws Exception {
        String body = mvc.perform(post(PATH).with(client(tenant)).contentType(APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("acknowledged"))
                .andReturn().getResponse().getContentAsString();
        return PATH + "/" + json.readTree(body).get("id").asText();
    }

    @Test
    void persistsReferencesNotesAndStatusHistory() throws Exception {
        String ticket = createTicket("customer");
        mvc.perform(post(ticket + "/note").with(client("customer")).contentType(APPLICATION_JSON)
                        .content("""
                                {"text":"Restarted router"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.author").value("ticket-client"));

        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(patch(ticket).with(client("customer")).contentType(APPLICATION_JSON)
                            .content("""
                                    {"status":"closed","statusChangeReason":"Restored"}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("closed"));
        }

        mvc.perform(get(ticket).with(client("customer")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusChangeHistory[*].status", contains("acknowledged", "closed")))
                .andExpect(jsonPath("$.statusChangeReason").value("Restored"))
                .andExpect(jsonPath("$.note[0].text").value("Restarted router"))
                .andExpect(jsonPath("$.relatedParty[0].partyOrPartyRole.id").value("P1"))
                .andExpect(jsonPath("$.relatedEntity[0].entity.id").value("S1"))
                .andExpect(jsonPath("$.externalIdentifier[0].owner").value("CRM"))
                .andExpect(jsonPath("$.priority").value("High"));
        mvc.perform(get(PATH).with(client("customer")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("closed"));
    }

    @Test
    void isolatesCustomersOnAllOperations() throws Exception {
        String ticket = createTicket("owner");
        mvc.perform(get(PATH).with(client("other"))).andExpect(jsonPath("$", empty()));
        mvc.perform(get(ticket).with(client("other"))).andExpect(status().isNotFound());
        mvc.perform(post(ticket + "/note").with(client("other")).contentType(APPLICATION_JSON)
                .content("{\"text\":\"test\"}")).andExpect(status().isNotFound());
        mvc.perform(patch(ticket).with(client("other")).contentType(APPLICATION_JSON)
                .content("{\"status\":\"closed\"}")).andExpect(status().isNotFound());
    }

    @Test
    void validatesRequestBodies() throws Exception {
        String ticket = createTicket("validation");
        mvc.perform(post(PATH).with(client("validation")).contentType(APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(ticket + "/note").with(client("validation")).contentType(APPLICATION_JSON)
                .content("{\"text\":\"  \"}")).andExpect(status().isBadRequest());
        mvc.perform(patch(ticket).with(client("validation")).contentType(APPLICATION_JSON)
                .content("{\"status\":\"pending\"}")).andExpect(status().isBadRequest());
        mvc.perform(patch(ticket).with(client("validation")).contentType(APPLICATION_JSON)
                .content("{}")).andExpect(status().isBadRequest());
    }

    @Test
    void protectsTicketOperationsAndPublishesSwagger() throws Exception {
        mvc.perform(get(PATH)).andExpect(status().isUnauthorized());
        mvc.perform(get(PATH).with(jwt().jwt(token -> token.claim("scope", "tickets.read"))))
                .andExpect(status().isForbidden());
        mvc.perform(post(PATH).with(jwt().jwt(token -> token.claim("scope", "tickets.read")
                .claim("tenant_id", "reader"))).contentType(APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isForbidden());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs/swagger-config"))
                .andExpect(jsonPath("$.url").value("/openapi/trouble-ticket.yaml"));
        mvc.perform(get("/openapi/trouble-ticket.yaml"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("addTroubleTicketNote")));
    }
}
