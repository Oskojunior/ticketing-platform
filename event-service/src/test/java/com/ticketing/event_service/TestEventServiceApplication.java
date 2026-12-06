package com.ticketing.event_service;

import org.springframework.boot.SpringApplication;

// Runs the service with a throwaway Testcontainers Postgres instead of the Compose one
public class TestEventServiceApplication {

	public static void main(String[] args) {
		SpringApplication.from(EventServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
