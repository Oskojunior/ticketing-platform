package com.ticketing.user_service.application;

/** Same exception (and message) for "no such user" and "wrong password", on purpose. */
public class InvalidCredentialsException extends RuntimeException {

	public InvalidCredentialsException() {
		super("Invalid email or password");
	}

}
