package tmf621.ticket.adapter.in.rest;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class SecurityConfig {
    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
                                "/openapi/trouble-ticket.yaml", "/actuator/health", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/tmf-api/**").hasAuthority("SCOPE_tickets.read")
                        .requestMatchers(HttpMethod.POST, "/tmf-api/**").hasAuthority("SCOPE_tickets.write")
                        .requestMatchers(HttpMethod.PATCH, "/tmf-api/**").hasAuthority("SCOPE_tickets.write")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(resource -> resource.jwt(Customizer.withDefaults()))
                .build();
    }
}
