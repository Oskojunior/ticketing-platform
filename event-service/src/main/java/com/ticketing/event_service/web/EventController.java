package com.ticketing.event_service.web;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ticketing.event_service.application.EventQueryService;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/events")
public class EventController {

	private final EventQueryService queries;

	public EventController(EventQueryService queries) {
		this.queries = queries;
	}

	@GetMapping
	public PageResponse<EventSummaryResponse> listUpcoming(
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return PageResponse.from(queries.listUpcoming(page, size), EventSummaryResponse::from);
	}

	@GetMapping("/{id}")
	public EventDetailsResponse details(@PathVariable UUID id) {
		return EventDetailsResponse.from(queries.getDetails(id));
	}

}
