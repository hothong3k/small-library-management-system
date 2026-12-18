package com.library.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Enables JPA auditing in a dedicated configuration class so WebMvc slice tests remain isolated.
 */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
