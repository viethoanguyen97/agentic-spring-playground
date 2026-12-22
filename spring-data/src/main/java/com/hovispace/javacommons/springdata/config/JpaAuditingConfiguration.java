package com.hovispace.javacommons.springdata.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Kept off the application class so slice tests can opt in or out. */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfiguration {}
