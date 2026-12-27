package tmf621.ticket.application.query;

import tmf621.ticket.domain.valueobject.TenantId;

import java.util.Objects;

public record ListTroubleTicketsQuery(TenantId tenantId) {
    public ListTroubleTicketsQuery {
        Objects.requireNonNull(tenantId, "tenantId");
    }
}
