package com.hovispace.javacommons.springgraphql;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;

import java.net.InetAddress;
import java.net.UnknownHostException;

@SpringBootApplication
public class SpringGraphQLApplication implements ApplicationListener<ApplicationReadyEvent> {

    private static final Logger LOGGER = LoggerFactory.getLogger(SpringGraphQLApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(SpringGraphQLApplication.class, args);
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        try {
            String ip = InetAddress.getLocalHost().getHostAddress();
            String port = event.getApplicationContext().getEnvironment().getProperty("local.server.port");
            LOGGER.info("GraphQL server listening on {}:{}", ip, port);
        } catch (UnknownHostException e) {
            LOGGER.warn("Could not resolve local host address", e);
        }
    }
}
