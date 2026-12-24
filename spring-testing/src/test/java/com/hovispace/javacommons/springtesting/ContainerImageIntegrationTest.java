package com.hovispace.javacommons.springtesting;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;

/**
 * Smoke test: builds the image from the root {@code Dockerfile}, starts it and calls it from outside.
 * Needs a running Docker daemon, and the runnable jar, which this module builds before its tests (see pom.xml).
 */
public class ContainerImageIntegrationTest {

    private static final String MODULE = "spring-testing";
    private static final int PORT = 8080;

    @Test
    public void test_that_the_image_starts_healthy_as_a_non_root_user() throws Exception {
        try (GenericContainer<?> application = new GenericContainer<>(image())
                .withEnv("JWT_ISSUER_URI", "http://localhost/not-contacted-at-startup")
                .withExposedPorts(PORT)
                .waitingFor(Wait.forHttp("/actuator/health/readiness"))) {
            application.start();

            HttpResponse<String> health = get(application, "/actuator/health");
            assertThat(health.statusCode()).isEqualTo(200);
            assertThat(health.body()).contains("\"status\":\"UP\"");
            assertThat(get(application, "/api/employees").statusCode()).isEqualTo(401);
            assertThat(application.execInContainer("id", "-u").getStdout().trim())
                    .isEqualTo("10001");
        }
    }

    private static ImageFromDockerfile image() throws IOException {
        Path jar = executableJar();
        return new ImageFromDockerfile()
                .withFileFromPath("Dockerfile", Path.of("..", "Dockerfile"))
                .withFileFromPath(MODULE + "/target/" + jar.getFileName(), jar)
                .withBuildArg("MODULE", MODULE);
    }

    private static Path executableJar() throws IOException {
        try (Stream<Path> files = Files.list(Path.of("target"))) {
            List<Path> jars =
                    files.filter(file -> file.toString().endsWith("-exec.jar")).toList();
            assertThat(jars).as("runnable jar in %s/target", MODULE).hasSize(1);
            return jars.getFirst();
        }
    }

    private static HttpResponse<String> get(GenericContainer<?> application, String path)
            throws IOException, InterruptedException {
        URI uri = URI.create("http://" + application.getHost() + ":" + application.getMappedPort(PORT) + path);
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}
