package com.ticketing.user_service;

import org.springframework.boot.SpringApplication;

/**
 * Runs the service from IntelliJ with a throwaway Postgres from Testcontainers,
 * so docker-compose is not needed. The regular UserServiceApplication uses the Compose database.
 */
public class TestUserServiceApplication {

	public static void main(String[] args) {
		SpringApplication.from(UserServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
