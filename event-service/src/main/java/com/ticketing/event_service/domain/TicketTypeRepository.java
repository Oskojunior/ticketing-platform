package com.ticketing.event_service.domain;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface TicketTypeRepository extends JpaRepository<TicketType, UUID> {

	List<TicketType> findByEventIdOrderByPriceAscNameAsc(UUID eventId);

	@Query("select count(t) > 0 from TicketType t where t.eventId = :eventId and t.available < t.totalQuantity")
	boolean anySoldForEvent(UUID eventId);

	@Modifying
	@Query("delete from TicketType t where t.id = :id and t.available = t.totalQuantity")
	int deleteIfNothingSold(UUID id);

	// One statement: the row lock makes check-and-decrement atomic, no read-modify-write race
	@Modifying
	@Query("update TicketType t set t.available = t.available - :quantity where t.id = :id and t.available >= :quantity")
	int reserveStock(UUID id, int quantity);

	@Modifying
	@Query("update TicketType t set t.available = t.available + :quantity where t.id = :id")
	int returnStock(UUID id, int quantity);

}
