package tmf621.ticket.domain.valueobject;

public record TenantId(String value) {
    public TenantId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Tenant ID is required");
        }
    }
}
