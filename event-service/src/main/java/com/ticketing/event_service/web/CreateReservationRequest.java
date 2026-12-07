package com.ticketing.event_service.web;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateReservationRequest(
		@NotNull UUID reservationId,
		@NotNull UUID userId,
		@NotEmpty @Size(max = 10) List<@Valid @NotNull Item> items) {

	public record Item(@NotNull UUID ticketTypeId, @Min(1) @Max(10) int quantity) {
	}

}
