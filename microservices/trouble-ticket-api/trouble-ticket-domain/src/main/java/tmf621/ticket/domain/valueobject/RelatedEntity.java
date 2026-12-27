package tmf621.ticket.domain.valueobject;

import java.util.Objects;

public record RelatedEntity(String role, ResourceRef entity) {
    public RelatedEntity {
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(entity, "entity");
    }
}
