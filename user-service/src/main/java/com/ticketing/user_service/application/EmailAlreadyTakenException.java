package com.ticketing.user_service.application;

public class EmailAlreadyTakenException extends RuntimeException {

	public EmailAlreadyTakenException() {
		super("Email is already registered");
	}

}
