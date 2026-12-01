package com.ticketing.user_service;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Starts a throwaway Postgres in Docker for tests. @ServiceConnection makes Spring Boot
 * point the datasource at it, overriding spring.datasource.* from application.properties.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

	@Bean
	@ServiceConnection
	PostgreSQLContainer postgresContainer() {
		// same version as docker-compose.yml
		return new PostgreSQLContainer(DockerImageName.parse("postgres:18-alpine"));
	}

}
