package com.hovispace.javacommons.elasticsearch;

import static org.assertj.core.api.Assertions.assertThat;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import com.hovispace.javacommons.elasticsearch.configuration.ElasticConfig;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = ElasticConfig.class)
public class ElasticsearchServerVersionIntegrationTest {

    @DynamicPropertySource
    static void elasticsearchProperties(DynamicPropertyRegistry registry) {
        ElasticsearchTestContainer.register(registry);
    }

    @Resource
    private ElasticsearchClient _client;

    @Test
    public void test_server_version_matches_client_version() throws Exception {
        assertThat(_client.info().version().number()).isEqualTo(ElasticsearchImages.clientVersion());
    }
}
