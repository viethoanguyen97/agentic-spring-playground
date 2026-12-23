package com.hovispace.javacommons.springtesting.security;

import static com.hovispace.javacommons.springtesting.config.SecurityConfiguration.EMPLOYEE_READER;
import static com.hovispace.javacommons.springtesting.config.SecurityConfiguration.EMPLOYEE_WRITER;
import static com.hovispace.javacommons.springtesting.config.SecurityConfiguration.MONITORING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hovispace.javacommons.springtesting.repository.EmployeeRepository;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Sends real signed tokens through the real decoder, so signature, issuer, audience and expiry are checked for real.
 * {@code @DirtiesContext}: the context points at an identity provider that stops with this class.
 */
@SpringBootTest(properties = "management.endpoints.web.exposure.include=health,info")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
public class EmployeeApiSecurityIntegrationTest {

    private static final TestIdentityProvider IDENTITY_PROVIDER = TestIdentityProvider.start();

    @DynamicPropertySource
    static void issuer(DynamicPropertyRegistry registry) {
        registry.add("JWT_ISSUER_URI", IDENTITY_PROVIDER::issuer);
    }

    @AfterAll
    static void stopIdentityProvider() {
        IDENTITY_PROVIDER.close();
    }

    @Autowired
    private MockMvc _mockMvc;

    @Autowired
    private EmployeeRepository _employeeRepository;

    @BeforeEach
    void clean_database() {
        _employeeRepository.deleteAllInBatch();
    }

    @Test
    public void test_that_requests_without_a_token_get_401_problem() throws Exception {
        for (MockHttpServletRequestBuilder request : employeeRequests()) {
            _mockMvc.perform(request)
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")))
                    .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.title").value("Unauthorized"))
                    .andExpect(jsonPath("$.detail").value("A valid bearer token is required."))
                    .andExpect(jsonPath("$.properties").doesNotExist());
        }
    }

    /** What a forged request from another site can carry: cookies, never a bearer token. */
    @Test
    public void test_that_cookies_do_not_authenticate_a_write_and_no_session_is_opened() throws Exception {
        String token = IDENTITY_PROVIDER.token(EMPLOYEE_WRITER);
        _mockMvc.perform(create().cookie(new Cookie("access_token", token), new Cookie("JSESSIONID", "abc")))
                .andExpect(status().isUnauthorized())
                .andExpect(result ->
                        assertThat(result.getRequest().getSession(false)).isNull());

        // Even a matching CSRF token does not replace the bearer token
        _mockMvc.perform(create().cookie(new Cookie("XSRF-TOKEN", "abc")).header("X-XSRF-TOKEN", "abc"))
                .andExpect(status().isUnauthorized());
        assertThat(_employeeRepository.count()).isZero();
    }

    @Test
    public void test_that_invalid_tokens_get_401() throws Exception {
        Date past = Date.from(Instant.now().minusSeconds(3600));
        List<String> invalidTokens = List.of(
                "not-a-jwt",
                IDENTITY_PROVIDER.token(IDENTITY_PROVIDER
                        .claims(EMPLOYEE_READER)
                        .expirationTime(past)
                        .build()),
                IDENTITY_PROVIDER.token(IDENTITY_PROVIDER
                        .claims(EMPLOYEE_READER)
                        .audience("another-api")
                        .build()),
                IDENTITY_PROVIDER.token(IDENTITY_PROVIDER
                        .claims(EMPLOYEE_READER)
                        .issuer("https://issuer.example")
                        .build()),
                // Right claims and key id, but signed with a key the issuer does not know
                TestIdentityProvider.sign(
                        IDENTITY_PROVIDER.claims(EMPLOYEE_READER).build(), TestIdentityProvider.newKey()));

        for (String token : invalidTokens) {
            _mockMvc.perform(withToken(get("/api/employees"), token))
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")))
                    .andExpect(jsonPath("$.status").value(401));
        }
    }

    @Test
    public void test_that_a_valid_token_without_roles_gets_403_problem() throws Exception {
        for (MockHttpServletRequestBuilder request : employeeRequests()) {
            _mockMvc.perform(withRoles(request))
                    .andExpect(status().isForbidden())
                    .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(403))
                    .andExpect(jsonPath("$.title").value("Forbidden"));
        }
    }

    @Test
    public void test_that_a_reader_can_read_but_not_write() throws Exception {
        _mockMvc.perform(withRoles(get("/api/employees"), EMPLOYEE_READER)).andExpect(status().isOk());
        _mockMvc.perform(withRoles(head("/api/employees"), EMPLOYEE_READER)).andExpect(status().isOk());
        _mockMvc.perform(withRoles(get("/api/employees/0"), EMPLOYEE_READER)).andExpect(status().isNotFound());

        for (MockHttpServletRequestBuilder request : List.of(create(), update(), delete("/api/employees/0"))) {
            _mockMvc.perform(withRoles(request, EMPLOYEE_READER)).andExpect(status().isForbidden());
        }
    }

    @Test
    public void test_that_a_writer_can_write_but_not_read() throws Exception {
        _mockMvc.perform(withRoles(create(), EMPLOYEE_WRITER)).andExpect(status().isCreated());
        _mockMvc.perform(withRoles(update(), EMPLOYEE_WRITER)).andExpect(status().isNotFound());
        _mockMvc.perform(withRoles(delete("/api/employees/0"), EMPLOYEE_WRITER)).andExpect(status().isNotFound());

        _mockMvc.perform(withRoles(get("/api/employees"), EMPLOYEE_WRITER)).andExpect(status().isForbidden());
        _mockMvc.perform(withRoles(get("/api/employees/0"), EMPLOYEE_WRITER)).andExpect(status().isForbidden());
    }

    @Test
    public void test_that_unlisted_paths_are_closed_to_everyone() throws Exception {
        for (String path : List.of("/", "/error", "/api/other", "/api/employees/0/salary")) {
            _mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
            _mockMvc.perform(withRoles(get(path), EMPLOYEE_READER, EMPLOYEE_WRITER, MONITORING))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    public void test_that_health_probes_are_public() throws Exception {
        for (String path : List.of("/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness")) {
            _mockMvc.perform(get(path)).andExpect(status().isOk());
        }
    }

    @Test
    public void test_that_protected_resource_metadata_is_public() throws Exception {
        _mockMvc.perform(get("/.well-known/oauth-protected-resource"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bearer_methods_supported[0]").value("header"));
    }

    @Test
    public void test_that_other_actuator_endpoints_need_the_monitoring_role() throws Exception {
        _mockMvc.perform(get("/actuator/info")).andExpect(status().isUnauthorized());
        _mockMvc.perform(withRoles(get("/actuator/info"), EMPLOYEE_READER)).andExpect(status().isForbidden());
        _mockMvc.perform(withRoles(get("/actuator/info"), MONITORING)).andExpect(status().isOk());
    }

    private static List<MockHttpServletRequestBuilder> employeeRequests() {
        return List.of(get("/api/employees"), get("/api/employees/0"), create(), update(), delete("/api/employees/0"));
    }

    private static MockHttpServletRequestBuilder create() {
        return post("/api/employees").contentType(APPLICATION_JSON).content("{\"name\":\"grapes\"}");
    }

    private static MockHttpServletRequestBuilder update() {
        return put("/api/employees/0").contentType(APPLICATION_JSON).content("{\"name\":\"grapes\",\"version\":0}");
    }

    private static MockHttpServletRequestBuilder withRoles(MockHttpServletRequestBuilder request, String... roles) {
        return withToken(request, IDENTITY_PROVIDER.token(roles));
    }

    private static MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }
}
