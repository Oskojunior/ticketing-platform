package com.ticketing.event_service.web;

import java.time.Instant;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateEventRequest(
		@NotBlank @Size(max = 200) String name,
		@Size(max = 2000) String description,
		@NotBlank @Size(max = 200) String venue,
		@NotNull @Future Instant startsAt,
		@NotNull Long version) {
}
