package com.ticketing.user_service.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.ticketing.user_service.application.EmailAlreadyTakenException;
import com.ticketing.user_service.application.InvalidCredentialsException;

@RestControllerAdvice
class ApiExceptionHandler {

	@ExceptionHandler(EmailAlreadyTakenException.class)
	ProblemDetail emailTaken(EmailAlreadyTakenException e) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
		problem.setTitle("Email already registered");
		return problem;
	}

	@ExceptionHandler(InvalidCredentialsException.class)
	ProblemDetail invalidCredentials(InvalidCredentialsException e) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
		problem.setTitle("Invalid credentials");
		return problem;
	}

}
