package com.ticketing.event_service.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.ticketing.event_service.application.DuplicateTicketTypeException;
import com.ticketing.event_service.application.EventNotFoundException;
import com.ticketing.event_service.application.NotEventOwnerException;
import com.ticketing.event_service.application.TicketTypeNotFoundException;
import com.ticketing.event_service.application.TicketsAlreadySoldException;
import com.ticketing.event_service.application.VersionConflictException;

@RestControllerAdvice
class ApiExceptionHandler {

	@ExceptionHandler({ EventNotFoundException.class, TicketTypeNotFoundException.class })
	ProblemDetail notFound(RuntimeException e) {
		return problem(HttpStatus.NOT_FOUND, "Not found", e.getMessage());
	}

	@ExceptionHandler(AuthenticationException.class)
	ProblemDetail unauthenticated(AuthenticationException e) {
		return problem(HttpStatus.UNAUTHORIZED, "Unauthenticated", "Missing or invalid user identity");
	}

	@ExceptionHandler(AccessDeniedException.class)
	ProblemDetail accessDenied(AccessDeniedException e) {
		return problem(HttpStatus.FORBIDDEN, "Forbidden", "You are not allowed to do this");
	}

	@ExceptionHandler(NotEventOwnerException.class)
	ProblemDetail notOwner(NotEventOwnerException e) {
		return problem(HttpStatus.FORBIDDEN, "Forbidden", e.getMessage());
	}

	@ExceptionHandler(VersionConflictException.class)
	ProblemDetail versionConflict(VersionConflictException e) {
		return problem(HttpStatus.CONFLICT, "Version conflict", e.getMessage());
	}

	// Two saves racing between our version check and the commit
	@ExceptionHandler(ObjectOptimisticLockingFailureException.class)
	ProblemDetail optimisticLock(ObjectOptimisticLockingFailureException e) {
		return versionConflict(new VersionConflictException());
	}

	@ExceptionHandler({ TicketsAlreadySoldException.class, DuplicateTicketTypeException.class })
	ProblemDetail conflict(RuntimeException e) {
		return problem(HttpStatus.CONFLICT, "Conflict", e.getMessage());
	}

	private static ProblemDetail problem(HttpStatus status, String title, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		return problem;
	}

}
