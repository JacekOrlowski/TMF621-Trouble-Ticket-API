package tmf621.ticket.domain.valueobject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TicketValueObjectsTest {
    private static final ResourceRef SERVICE = new ResourceRef("S1", "/services/S1", "Broadband", "EntityRef", "Service");
    private static final TicketDescription DESCRIPTION = new TicketDescription("No connection");

    @Test
    void identifiersAreTypedAndCanBeRestoredFromUuids() {
        UUID uuid = UUID.randomUUID();
        assertEquals(new TroubleTicketId(uuid), new TroubleTicketId(uuid));
        assertEquals(new NoteId(uuid), new NoteId(uuid));
        assertNotEquals(new TroubleTicketId(uuid), new NoteId(uuid));
        assertNotEquals(TroubleTicketId.generate(), TroubleTicketId.generate());
        assertNotEquals(NoteId.generate(), NoteId.generate());
        assertThrows(NullPointerException.class, () -> new TroubleTicketId(null));
        assertThrows(NullPointerException.class, () -> new NoteId(null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    void rejectsMissingOrBlankRequiredValues(String invalid) {
        assertThrows(IllegalArgumentException.class, () -> new TenantId(invalid));
        assertThrows(IllegalArgumentException.class, () -> new TicketDescription(invalid));
        assertThrows(IllegalArgumentException.class, () -> details(DESCRIPTION, invalid, "Incident"));
        assertThrows(IllegalArgumentException.class, () -> details(DESCRIPTION, "Major", invalid));
    }

    @Test
    void preservesRequiredValuesAndAllowsOmittedOptionalFields() {
        assertEquals("Tenant-A", new TenantId("Tenant-A").value());
        assertNotEquals(new TenantId("Tenant-A"), new TenantId("tenant-a"));
        TicketDetails details = details(DESCRIPTION, "Major", "Incident");
        assertEquals("No connection", details.description().value());
        assertEquals("Major", details.severity());
        assertEquals("Incident", details.ticketType());
        assertNull(details.priority());
        assertThrows(NullPointerException.class, () -> details(null, "Major", "Incident"));
    }

    @Test
    void referencesRequireAnIdAndRelationshipsRequireBothRoleAndReference() {
        ResourceRef party = new ResourceRef("P1", null, null, null, null);
        assertEquals(party, new RelatedParty("customer", party).partyOrPartyRole());
        assertEquals("42", new ExternalIdentifier("42", null, null).id());
        assertThrows(NullPointerException.class, () -> new ExternalIdentifier(null, "CRM", null));
        assertThrows(NullPointerException.class, () -> new ResourceRef(null, null, null, null, null));
        assertThrows(NullPointerException.class, () -> new RelatedEntity(null, SERVICE));
        assertThrows(NullPointerException.class, () -> new RelatedEntity("affectedService", null));
        assertThrows(NullPointerException.class, () -> new RelatedParty(null, party));
        assertThrows(NullPointerException.class, () -> new RelatedParty("customer", null));
    }

    @Test
    void detailsKeepOrderedImmutableCopiesOfAllReferences() {
        var ids = new ArrayList<>(List.of(new ExternalIdentifier("1", "CRM", "Incident"),
                new ExternalIdentifier("2", "OSS", "Fault")));
        var entities = new ArrayList<>(List.of(new RelatedEntity("affectedService", SERVICE)));
        var parties = new ArrayList<>(List.of(new RelatedParty("customer",
                new ResourceRef("P1", "/parties/P1", "Customer", "PartyRef", "Individual"))));
        TicketDetails details = new TicketDetails("TroubleTicket", "Outage", DESCRIPTION,
                "Major", "Incident", "High", ids, entities, parties);
        ids.clear();
        entities.clear();
        parties.clear();

        assertEquals(List.of("1", "2"), details.externalIdentifiers().stream().map(ExternalIdentifier::id).toList());
        assertEquals(SERVICE, details.relatedEntities().getFirst().entity());
        assertEquals("P1", details.relatedParties().getFirst().partyOrPartyRole().id());
        assertThrows(UnsupportedOperationException.class, () -> details.externalIdentifiers().clear());
        assertThrows(UnsupportedOperationException.class, () -> details.relatedEntities().clear());
        assertThrows(UnsupportedOperationException.class, () -> details.relatedParties().clear());
    }

    private TicketDetails details(TicketDescription description, String severity, String type) {
        return new TicketDetails(null, null, description, severity, type, null, List.of(), List.of(), List.of());
    }
}
