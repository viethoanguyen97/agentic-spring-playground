package com.hovispace.javacommons.springtesting.config;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Security errors happen in the filter chain, before {@code RestExceptionHandler} can see them. This gives them the
 * same RFC 9457 body. Status and {@code WWW-Authenticate} header come from Spring Security's bearer token handlers.
 */
public class ProblemDetailSecurityErrorHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final AuthenticationEntryPoint _entryPoint = new BearerTokenAuthenticationEntryPoint();
    private final AccessDeniedHandler _accessDeniedHandler = new BearerTokenAccessDeniedHandler();
    private final JsonMapper _jsonMapper;

    public ProblemDetailSecurityErrorHandler(JsonMapper jsonMapper) {
        _jsonMapper = jsonMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException exception)
            throws IOException, ServletException {
        _entryPoint.commence(request, response, exception);
        writeProblem(request, response, "A valid bearer token is required.");
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException exception)
            throws IOException, ServletException {
        if (exception instanceof CsrfException) {
            // Only a request without a bearer token gets a CSRF check, so what it lacks is the token: 401, not 403.
            commence(request, response, new InsufficientAuthenticationException("No bearer token", exception));
            return;
        }
        _accessDeniedHandler.handle(request, response, exception);
        writeProblem(request, response, "The token does not grant access to this resource.");
    }

    private void writeProblem(HttpServletRequest request, HttpServletResponse response, String detail)
            throws IOException {
        ProblemDetail problem = ProblemDetail.forStatus(response.getStatus());
        problem.setDetail(detail);
        problem.setInstance(URI.create(request.getRequestURI()));
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        _jsonMapper.writeValue(response.getOutputStream(), problem);
    }
}
