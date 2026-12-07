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
import com.ticketing.event_service.application.InvalidReservationException;
import com.ticketing.event_service.application.NotEnoughTicketsException;
import com.ticketing.event_service.application.NotEventOwnerException;
import com.ticketing.event_service.application.ReservationIdConflictException;
import com.ticketing.event_service.application.ReservationNotFoundException;
import com.ticketing.event_service.application.ReservationNotHeldException;
import com.ticketing.event_service.application.TicketTypeNotFoundException;
import com.ticketing.event_service.application.TicketsAlreadySoldException;
import com.ticketing.event_service.application.VersionConflictException;

@RestControllerAdvice
class ApiExceptionHandler {

	@ExceptionHandler({ EventNotFoundException.class, TicketTypeNotFoundException.class, ReservationNotFoundException.class })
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

	@ExceptionHandler(NotEnoughTicketsException.class)
	ProblemDetail notEnoughTickets(NotEnoughTicketsException e) {
		return problem(HttpStatus.CONFLICT, "Not enough tickets", e.getMessage());
	}

	@ExceptionHandler(ReservationNotHeldException.class)
	ProblemDetail notHeld(ReservationNotHeldException e) {
		return problem(HttpStatus.CONFLICT, "Reservation not held", e.getMessage());
	}

	@ExceptionHandler(ReservationIdConflictException.class)
	ProblemDetail reservationIdReused(ReservationIdConflictException e) {
		return problem(HttpStatus.UNPROCESSABLE_CONTENT, "Reservation id reused", e.getMessage());
	}

	@ExceptionHandler(InvalidReservationException.class)
	ProblemDetail invalidReservation(InvalidReservationException e) {
		return problem(HttpStatus.BAD_REQUEST, "Invalid reservation", e.getMessage());
	}

	private static ProblemDetail problem(HttpStatus status, String title, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		return problem;
	}

}
