package com.praveen.tickets.config;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Explicit JPA / Hibernate wiring.
 *
 * <p>Spring Boot would auto-configure all of this, but the configuration is
 * stated here on purpose so the Hibernate layer is visible and deliberate:
 * {@code Ticket} is a JPA {@code @Entity} scanned from
 * {@code com.praveen.tickets.model}, {@code TicketRepository} is a Spring
 * Data JPA repository backed by Hibernate (the JPA provider bundled with
 * spring-boot-starter-data-jpa), and the Hibernate dialect / batch settings
 * live in {@code application-mysql.properties} /
 * {@code application.properties}.</p>
 */
@Configuration
@EntityScan(basePackages = "com.praveen.tickets.model")
@EnableJpaRepositories(basePackages = "com.praveen.tickets.repository")
public class JpaConfig {
}
