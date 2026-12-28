package tmf621.ticket.domain.valueobject;

public record TicketDescription(String value) {
    public TicketDescription {
        if (value == null || value.matches("\\s*")) {
            throw new IllegalArgumentException("Ticket description is required");
        }
    }
}
