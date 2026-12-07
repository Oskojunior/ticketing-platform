package com.ticketing.event_service.application;

import java.time.Clock;
import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// Safe to run on several instances at once: expiring is a conditional update, a hold is released only once
@Component
class ReservationExpiryJob {

	private static final Logger log = LoggerFactory.getLogger(ReservationExpiryJob.class);

	private final ReservationService reservations;
	private final Clock clock;

	ReservationExpiryJob(ReservationService reservations, Clock clock) {
		this.reservations = reservations;
		this.clock = clock;
	}

	@Scheduled(fixedDelayString = "${reservations.expiry-check-interval}")
	void releaseExpiredHolds() {
		int released = reservations.releaseExpired(Instant.now(clock));
		if (released > 0) {
			log.info("Released {} expired reservation holds", released);
		}
	}

}
