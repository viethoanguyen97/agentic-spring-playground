package com.hovispace.javacommons.springtesting.config;

import jakarta.servlet.DispatcherType;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.EndpointRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import tools.jackson.databind.json.JsonMapper;

/**
 * The API is an OAuth2 resource server: it accepts JWTs from the configured issuer and never logs anybody in.
 * Closed by default: a path that is not listed here is refused, also for a valid token.
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfiguration {

    public static final String EMPLOYEE_READER = "EMPLOYEE_READER";
    public static final String EMPLOYEE_WRITER = "EMPLOYEE_WRITER";
    public static final String MONITORING = "MONITORING";

    private static final String[] EMPLOYEES = {"/api/employees", "/api/employees/*"};
    // Without Swagger UI (the default) its paths answer 404.
    private static final String[] API_DESCRIPTION = {
        "/v3/api-docs", "/v3/api-docs.yaml", "/v3/api-docs/swagger-config", "/swagger-ui.html", "/swagger-ui/**"
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JsonMapper jsonMapper) {
        ProblemDetailSecurityErrorHandler errorHandler = new ProblemDetailSecurityErrorHandler(jsonMapper);
        return http.authorizeHttpRequests(requests -> requests
                        // The container's internal forward that renders an error; a direct GET /error stays closed.
                        .dispatcherTypeMatchers(DispatcherType.ERROR)
                        .permitAll()
                        .requestMatchers(EndpointRequest.to("health"))
                        .permitAll()
                        .requestMatchers(EndpointRequest.toAnyEndpoint())
                        .hasRole(MONITORING)
                        // Public on purpose: it holds no secret, and a client needs it to learn how to get in.
                        .requestMatchers(HttpMethod.GET, API_DESCRIPTION)
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, EMPLOYEES)
                        .hasRole(EMPLOYEE_READER)
                        .requestMatchers(HttpMethod.HEAD, EMPLOYEES)
                        .hasRole(EMPLOYEE_READER)
                        .requestMatchers(HttpMethod.POST, EMPLOYEES)
                        .hasRole(EMPLOYEE_WRITER)
                        .requestMatchers(HttpMethod.PUT, EMPLOYEES)
                        .hasRole(EMPLOYEE_WRITER)
                        .requestMatchers(HttpMethod.DELETE, EMPLOYEES)
                        .hasRole(EMPLOYEE_WRITER)
                        .anyRequest()
                        .denyAll())
                .oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults())
                        .authenticationEntryPoint(errorHandler)
                        .accessDeniedHandler(errorHandler))
                .exceptionHandling(exceptions ->
                        exceptions.authenticationEntryPoint(errorHandler).accessDeniedHandler(errorHandler))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Requests with a bearer token are exempt (Spring Security adds that rule for a resource server). The
                // cookie repository keeps the server stateless; the default one would open a session.
                .csrf(csrf -> csrf.csrfTokenRepository(new CookieCsrfTokenRepository()))
                .build();
    }
}
