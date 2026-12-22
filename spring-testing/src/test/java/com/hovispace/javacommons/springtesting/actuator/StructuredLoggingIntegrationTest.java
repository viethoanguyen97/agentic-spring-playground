package com.hovispace.javacommons.springtesting.actuator;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.tracing.test.autoconfigure.AutoConfigureTracing;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.test.annotation.DirtiesContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Own class with {@code @DirtiesContext}: logging is JVM-wide, so the JSON format must not leak to other tests. */
@SpringBootTest(properties = "logging.structured.format.console=ecs")
@AutoConfigureTracing
@ExtendWith(OutputCaptureExtension.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
public class StructuredLoggingIntegrationTest {

    private static final Logger LOGGER = LoggerFactory.getLogger(StructuredLoggingIntegrationTest.class);

    /** An earlier test class may have initialised logging already, and Boot then keeps that format. */
    @BeforeAll
    static void resetLoggingSystem() {
        LoggingSystem.get(StructuredLoggingIntegrationTest.class.getClassLoader())
                .cleanUp();
    }

    @Autowired
    private Tracer _tracer;

    @Test
    public void test_that_console_logs_are_ecs_json_with_the_trace_id(CapturedOutput output) {
        String marker = "marker-" + UUID.randomUUID();
        Span span = _tracer.nextSpan().name("log-test").start();
        try (Tracer.SpanInScope ignored = _tracer.withSpan(span)) {
            LOGGER.info(marker);
        } finally {
            span.end();
        }

        String line = output.getAll()
                .lines()
                .filter(l -> l.contains(marker))
                .findFirst()
                .orElseThrow();
        JsonNode json = new ObjectMapper().readTree(line);
        assertThat(json.isObject()).isTrue();
        assertThat(line).contains(span.context().traceId());
    }
}
