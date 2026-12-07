package com.ticketing.event_service.application;

import com.ticketing.event_service.domain.Reservation;

public record ReservationResult(Reservation reservation, boolean created) {
}
