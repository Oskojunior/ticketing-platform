package com.ticketing.event_service.web;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ticketing.event_service.application.ReservationResult;
import com.ticketing.event_service.application.ReservationService;
import com.ticketing.event_service.domain.ReservationItem;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/internal/reservations")
@Tag(name = "Internal: reservations", description = "Called by order-service only; the gateway does not route /internal")
class ReservationController {

	private final ReservationService reservations;

	ReservationController(ReservationService reservations) {
		this.reservations = reservations;
	}

	// 201 for a new hold, 200 when the same reservationId is sent again (a retry after a timeout)
	@PostMapping
	ResponseEntity<ReservationResponse> reserve(@Valid @RequestBody CreateReservationRequest request) {
		ReservationResult result = reservations.reserve(request.reservationId(), request.userId(),
				request.items().stream().map(item -> new ReservationItem(item.ticketTypeId(), item.quantity())).toList());
		ReservationResponse body = ReservationResponse.from(result.reservation());
		return result.created()
				? ResponseEntity.created(URI.create("/internal/reservations/" + body.id())).body(body)
				: ResponseEntity.ok(body);
	}

	@GetMapping("/{id}")
	ReservationResponse get(@PathVariable UUID id) {
		return ReservationResponse.from(reservations.get(id));
	}

	@PostMapping("/{id}/confirm")
	ReservationResponse confirm(@PathVariable UUID id) {
		return ReservationResponse.from(reservations.confirm(id));
	}

	@PostMapping("/{id}/release")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void release(@PathVariable UUID id) {
		reservations.release(id);
	}

}
