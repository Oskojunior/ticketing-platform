package com.ticketing.user_service;

import org.springframework.boot.SpringApplication;

// Runs the service with a throwaway Testcontainers Postgres instead of the Compose one
public class TestUserServiceApplication {

	public static void main(String[] args) {
		SpringApplication.from(UserServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
