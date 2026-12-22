package com.hovispace.javacommons.elasticsearch;

import static org.assertj.core.api.Assertions.assertThat;

import co.elastic.clients.transport.Version;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

public class ElasticsearchImagesUnitTest {

    private static final Pattern COMPOSE_IMAGE = Pattern.compile(
            "image:\\s*(docker\\.elastic\\.co/(?:elasticsearch/elasticsearch|kibana/kibana)):(\\S+)");

    @Test
    public void test_compose_images_match_client_version() throws IOException {
        String compose = Files.readString(Path.of("docker-compose.yml"));
        Matcher matcher = COMPOSE_IMAGE.matcher(compose);
        List<String> repositories = new ArrayList<>();
        List<String> tags = new ArrayList<>();
        while (matcher.find()) {
            repositories.add(matcher.group(1));
            tags.add(matcher.group(2));
        }

        assertThat(repositories)
                .containsExactlyInAnyOrder(
                        ElasticsearchImages.ELASTICSEARCH_REPOSITORY, ElasticsearchImages.KIBANA_REPOSITORY);
        assertThat(tags).containsOnly(ElasticsearchImages.clientVersion());
    }

    @Test
    public void test_test_image_uses_client_version() {
        assertThat(ElasticsearchImages.elasticsearchImage().getVersionPart())
                .isEqualTo(ElasticsearchImages.clientVersion());
        assertThat(ElasticsearchImages.elasticsearchImage().getUnversionedPart())
                .isEqualTo(ElasticsearchImages.ELASTICSEARCH_REPOSITORY);
    }

    @Test
    public void test_client_version_is_a_release_version() {
        Version version = Version.VERSION;

        assertThat(version).isNotNull();
        assertThat(ElasticsearchImages.clientVersion())
                .matches("\\d+\\.\\d+\\.\\d+")
                .isEqualTo(version.major() + "." + version.minor() + "." + version.maintenance());
    }
}
