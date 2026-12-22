package com.hovispace.javacommons.elasticsearch;

import co.elastic.clients.transport.Version;
import org.testcontainers.utility.DockerImageName;

/**
 * Server image names for the tests. The tag is the version of the {@code elasticsearch-java} client on the
 * classpath, so the test server follows client upgrades. Kept apart from {@link ElasticsearchTestContainer}
 * because that class starts a container when it is loaded; this one needs no Docker.
 */
public final class ElasticsearchImages {

    static final String ELASTICSEARCH_REPOSITORY = "docker.elastic.co/elasticsearch/elasticsearch";
    static final String KIBANA_REPOSITORY = "docker.elastic.co/kibana/kibana";

    private ElasticsearchImages() {}

    /** The release version of the Java client, as {@code major.minor.maintenance}. */
    public static String clientVersion() {
        Version version = Version.VERSION;
        if (version == null) {
            throw new IllegalStateException("The elasticsearch-java client version is unknown (Version.VERSION)");
        }
        if (version.isPreRelease() || version.maintenance() < 0) {
            throw new IllegalStateException(
                    "The elasticsearch-java client version is not a release version: " + version);
        }
        return version.major() + "." + version.minor() + "." + version.maintenance();
    }

    public static DockerImageName elasticsearchImage() {
        return DockerImageName.parse(ELASTICSEARCH_REPOSITORY + ":" + clientVersion());
    }
}
