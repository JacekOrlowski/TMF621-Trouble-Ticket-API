package tmf621.ticket.adapter.in.rest;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import tmf621.ticket.domain.valueobject.TenantId;

@Component
class JwtTenantResolver {
    TenantId tenantId() {
        String tenant = principal().getClaimAsString("tenant_id");
        if (!StringUtils.hasText(tenant)) {
            throw new AccessDeniedException("Missing tenant_id");
        }
        return new TenantId(tenant);
    }

    String subject() {
        return principal().getSubject();
    }

    private Jwt principal() {
        return (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
