package tmf621.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "tmf.public-base-url=https://tickets.example/tmf-api/troubleTicket/v5")
@AutoConfigureMockMvc
@Testcontainers
class TroubleTicketApiTest {
    private static final String PATH = "/tmf-api/troubleTicket/v5/troubleTicket";
    private static final String REQUEST = """
            {
              "@type":"TroubleTicket", "name":"Outage",
              "description":"No internet connection", "severity":"Major", "ticketType":"Incident",
              "priority":"High",
              "externalIdentifier":[{"id":"INC-42","owner":"CRM","externalIdentifierType":"Incident"}],
              "relatedEntity":[{"role":"affectedService","entity":{
                "id":"S1","name":"Broadband","href":"/services/S1","@type":"EntityRef","@referredType":"Service"
              }}],
              "relatedParty":[{"role":"customer","partyOrPartyRole":{
                "id":"P1","name":"Customer","href":"/parties/P1","@type":"PartyRef","@referredType":"Individual"
              }}]
            }
            """;
    private static final String CLOSE = """
            {"status":"closed","statusChangeReason":"Restored"}
            """;
    private static final String NOTE = """
            {"text":"Restarted router"}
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
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate transactions;

    private RequestPostProcessor client(String tenant) {
        return jwt().jwt(token -> token.subject("ticket-client").claim("tenant_id", tenant)
                .claim("scope", "tickets.read tickets.write"));
    }

    private String createTicket(String tenant) throws Exception {
        var response = mvc.perform(post(PATH).with(client(tenant)).contentType(APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("acknowledged"))
                .andReturn().getResponse();
        JsonNode ticket = json.readTree(response.getContentAsString());
        String path = PATH + "/" + UUID.fromString(ticket.get("id").asText());
        assertThat(response.getHeader("Location")).isEqualTo("https://tickets.example" + path);
        assertThat(ticket.get("href").asText()).isEqualTo(response.getHeader("Location"));
        return path;
    }

    private JsonNode retrieve(String path, String tenant) throws Exception {
        var response = mvc.perform(get(path).with(client(tenant)))
                .andExpect(status().isOk()).andReturn().getResponse();
        return json.readTree(response.getContentAsString());
    }

    private MockHttpServletRequestBuilder close(String ticket) {
        return patch(ticket).contentType(APPLICATION_JSON).content(CLOSE);
    }

    private MockHttpServletRequestBuilder addNote(String ticket) {
        return post(ticket + "/note").contentType(APPLICATION_JSON).content(NOTE);
    }

    @Test
    void acceptsOnlyRequiredFieldsWithoutExternalIdentifier() throws Exception {
        mvc.perform(post(PATH).with(client("minimal")).contentType(APPLICATION_JSON).content("""
                        {"description":"No signal","severity":"Minor","ticketType":"Incident"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("acknowledged"))
                .andExpect(jsonPath("$.statusChangeHistory[*].status", contains("acknowledged")));
    }

    @Test
    void createsAcknowledgedTicketWithInitialHistoryAndAllReferences() throws Exception {
        String path = createTicket("creation");
        JsonNode ticket = retrieve(path, "creation");
        json.readTree(REQUEST).fields().forEachRemaining(field ->
                assertThat(ticket.get(field.getKey())).as(field.getKey()).isEqualTo(field.getValue()));
        assertThat(ticket.get("href").asText()).isEqualTo("https://tickets.example" + path);
        assertThat(ticket.get("status").asText()).isEqualTo("acknowledged");
        assertThat(ticket.get("statusChangeHistory").size()).isEqualTo(1);
        JsonNode initial = ticket.at("/statusChangeHistory/0");
        assertThat(initial.get("status")).isEqualTo(ticket.get("status"));
        assertThat(initial.get("statusChangeDate")).isEqualTo(ticket.get("creationDate"));
        assertThat(ticket.get("statusChangeDate")).isEqualTo(ticket.get("creationDate"));
        assertThat(ticket.get("lastUpdate")).isEqualTo(ticket.get("creationDate"));
    }

    @Test
    void listsDistinctTicketsNewestFirstEvenWithTheSameExternalIdentifier() throws Exception {
        String first = createTicket("listing");
        String second = createTicket("listing");
        assertThat(second).isNotEqualTo(first);
        mvc.perform(close(first).with(client("listing"))).andExpect(status().isOk());
        mvc.perform(get(PATH).with(client("listing")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].href", contains("https://tickets.example" + second,
                        "https://tickets.example" + first)))
                .andExpect(jsonPath("$[*].status", contains("acknowledged", "closed")));
    }

    @Test
    void repeatedClosurePreservesOriginalReasonTimestampsAndHistory() throws Exception {
        String ticket = createTicket("closure");
        mvc.perform(close(ticket).with(client("closure")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("closed"))
                .andExpect(jsonPath("$.statusChangeHistory[*].status", contains("acknowledged", "closed")))
                .andExpect(jsonPath("$.statusChangeHistory[1].statusChangeReason").value("Restored"));
        JsonNode closed = retrieve(ticket, "closure");
        assertThat(closed.get("statusChangeReason").asText()).isEqualTo("Restored");
        assertThat(closed.at("/statusChangeHistory/1/statusChangeDate")).isEqualTo(closed.get("lastUpdate"));
        assertThat(closed.get("statusChangeDate")).isEqualTo(closed.get("lastUpdate"));

        mvc.perform(patch(ticket).with(client("closure")).contentType(APPLICATION_JSON).content("""
                        {"status":"closed","statusChangeReason":"Different reason"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusChangeReason").value("Restored"));
        assertThat(retrieve(ticket, "closure")).isEqualTo(closed);
    }

    @Test
    void appendsNotesBeforeAndAfterClosureUsingJwtSubject() throws Exception {
        String ticket = createTicket("notes");
        mvc.perform(addNote(ticket).with(client("notes")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.author").value("ticket-client"))
                .andExpect(jsonPath("$.text").value("Restarted router"));
        JsonNode open = retrieve(ticket, "notes");
        assertThat(open.get("lastUpdate")).isEqualTo(open.at("/note/0/date"));
        assertThat(Instant.parse(open.get("lastUpdate").asText()))
                .isAfter(Instant.parse(open.get("creationDate").asText()));

        mvc.perform(close(ticket).with(client("notes"))).andExpect(status().isOk());
        JsonNode closed = retrieve(ticket, "notes");
        var author = jwt().jwt(token -> token.subject("agent-42").claim("tenant_id", "notes")
                .claim("scope", "tickets.write"));
        var response = mvc.perform(post(ticket + "/note").with(author).contentType(APPLICATION_JSON)
                        .content("{\"text\":\"Confirmed\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.author").value("agent-42"))
                .andReturn().getResponse();
        JsonNode note = json.readTree(response.getContentAsString());
        JsonNode updated = retrieve(ticket, "notes");
        assertThat(updated.get("note").size()).isEqualTo(2);
        assertThat(updated.at("/note/0/text").asText()).isEqualTo("Restarted router");
        assertThat(updated.at("/note/1/id")).isEqualTo(note.get("id"));
        assertThat(updated.at("/note/1/author").asText()).isEqualTo("agent-42");
        assertThat(updated.at("/note/1/text").asText()).isEqualTo("Confirmed");
        assertThat(updated.get("status").asText()).isEqualTo("closed");
        assertThat(updated.get("statusChangeHistory")).isEqualTo(closed.get("statusChangeHistory"));
        assertThat(updated.get("lastUpdate")).isEqualTo(updated.at("/note/1/date"));
        assertThat(Instant.parse(updated.get("lastUpdate").asText()))
                .isAfter(Instant.parse(closed.get("lastUpdate").asText()));
    }

    @Test
    void isolatesCustomersOnAllOperations() throws Exception {
        String ticket = createTicket("owner");
        mvc.perform(get(PATH).with(client("other"))).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
        mvc.perform(get(ticket).with(client("other"))).andExpect(status().isNotFound());
        mvc.perform(addNote(ticket).with(client("other"))).andExpect(status().isNotFound());
        mvc.perform(close(ticket).with(client("other"))).andExpect(status().isNotFound());
        JsonNode unchanged = retrieve(ticket, "owner");
        assertThat(unchanged.get("status").asText()).isEqualTo("acknowledged");
        assertThat(unchanged.get("note").size()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"description", "severity", "ticketType"})
    void rejectsMissingOrBlankRequiredFields(String field) throws Exception {
        ObjectNode request = (ObjectNode) json.readTree(REQUEST);
        request.remove(field);
        mvc.perform(post(PATH).with(client("validation")).contentType(APPLICATION_JSON).content(request.toString()))
                .andExpect(status().isBadRequest());
        request.put(field, "  ");
        mvc.perform(post(PATH).with(client("validation")).contentType(APPLICATION_JSON).content(request.toString()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidUpdatesWithoutChangingState() throws Exception {
        String ticket = createTicket("validation");
        JsonNode before = retrieve(ticket, "validation");
        mvc.perform(addNote(ticket).with(client("validation")).content("{\"text\":\"  \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(close(ticket).with(client("validation")).content("{\"status\":\"pending\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(close(ticket).with(client("validation")).content("{}"))
                .andExpect(status().isBadRequest());
        assertThat(retrieve(ticket, "validation")).isEqualTo(before);
    }

    @Test
    void requiresTokenTenantAndCorrectScope() throws Exception {
        String ticket = createTicket("scopes");
        var reader = jwt().jwt(token -> token.claim("scope", "tickets.read").claim("tenant_id", "scopes"));
        var writer = jwt().jwt(token -> token.claim("scope", "tickets.write").claim("tenant_id", "scopes"));
        mvc.perform(get(PATH)).andExpect(status().isUnauthorized());
        mvc.perform(post(PATH).contentType(APPLICATION_JSON).content(REQUEST)).andExpect(status().isUnauthorized());
        mvc.perform(get(PATH).with(jwt().jwt(token -> token.claim("scope", "tickets.read"))))
                .andExpect(status().isForbidden());
        mvc.perform(get(ticket).with(reader)).andExpect(status().isOk());
        mvc.perform(get(ticket).with(writer)).andExpect(status().isForbidden());
        mvc.perform(get(PATH).with(writer)).andExpect(status().isForbidden());
        mvc.perform(post(PATH).with(reader).contentType(APPLICATION_JSON).content(REQUEST))
                .andExpect(status().isForbidden());
        mvc.perform(close(ticket).with(reader)).andExpect(status().isForbidden());
        mvc.perform(addNote(ticket).with(reader)).andExpect(status().isForbidden());
    }

    @Test
    void publishesSwaggerWithoutAuthentication() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs/swagger-config"))
                .andExpect(jsonPath("$.url").value("/openapi/trouble-ticket.yaml"));
        mvc.perform(get("/openapi/trouble-ticket.yaml"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("addTroubleTicketNote")));
    }

    @Test
    void concurrentUpdateReturnsConflictAndRollsBackClosure() throws Exception {
        String ticket = createTicket("conflict");
        UUID id = UUID.fromString(ticket.substring(PATH.length() + 1));
        try (var executor = Executors.newSingleThreadExecutor()) {
            var result = transactions.execute(status -> {
                // Hold the row lock until PATCH has read the old version and is waiting to update it.
                int rows = jdbc.update("update trouble_ticket set name = ?, version = version + 1 where id = ?",
                        "Winner", id);
                assertThat(rows).isOne();
                var request = executor.submit(() -> mvc.perform(close(ticket).with(client("conflict"))));
                await().pollInSameThread().atMost(Duration.ofSeconds(10)).until(() ->
                        jdbc.queryForObject("""
                                select exists (
                                    select 1 from pg_stat_activity
                                    where pg_backend_pid() = any(pg_blocking_pids(pid))
                                )
                                """, Boolean.class));
                return request;
            });
            result.get(15, TimeUnit.SECONDS).andExpect(status().isConflict());
        }
        JsonNode current = retrieve(ticket, "conflict");
        assertThat(current.get("name").asText()).isEqualTo("Winner");
        assertThat(current.get("status").asText()).isEqualTo("acknowledged");
        assertThat(current.get("statusChangeHistory").size()).isEqualTo(1);
    }
}
