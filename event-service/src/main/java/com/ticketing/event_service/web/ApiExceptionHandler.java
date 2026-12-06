package com.ticketing.event_service.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.ticketing.event_service.application.EventNotFoundException;

@RestControllerAdvice
class ApiExceptionHandler {

	@ExceptionHandler(EventNotFoundException.class)
	ProblemDetail eventNotFound(EventNotFoundException e) {
		return problem(HttpStatus.NOT_FOUND, "Event not found", e.getMessage());
	}

	private static ProblemDetail problem(HttpStatus status, String title, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		return problem;
	}

}
