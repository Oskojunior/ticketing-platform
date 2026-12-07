package com.ticketing.event_service.domain;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

// Status changes are conditional UPDATEs: when two callers race, the row lock lets exactly one match
public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("""
			update Reservation r set r.status = com.ticketing.event_service.domain.ReservationStatus.CONFIRMED
			where r.id = :id
			  and r.status = com.ticketing.event_service.domain.ReservationStatus.HELD
			  and r.expiresAt > :now""")
	int confirmIfHeld(UUID id, Instant now);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("""
			update Reservation r set r.status = com.ticketing.event_service.domain.ReservationStatus.RELEASED
			where r.id = :id
			  and r.status <> com.ticketing.event_service.domain.ReservationStatus.RELEASED""")
	int releaseIfActive(UUID id);

}
