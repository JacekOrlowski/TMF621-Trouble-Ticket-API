package tmf621.ticket.domain.valueobject;

import java.util.Objects;

public record ResourceRef(String id, String href, String name, String atType, String atReferredType) {
    public ResourceRef {
        Objects.requireNonNull(id, "id");
    }
}
