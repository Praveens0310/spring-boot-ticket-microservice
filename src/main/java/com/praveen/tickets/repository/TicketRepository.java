package com.praveen.tickets.repository;

import com.praveen.tickets.model.Ticket;
import com.praveen.tickets.model.TicketPriority;
import com.praveen.tickets.model.TicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Data access for tickets. The list query filters on any combination of
 * status / priority / category (each optional) and always pages.
 */
@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    @Query("SELECT t FROM Ticket t "
            + "WHERE (:status IS NULL OR t.status = :status) "
            + "AND (:priority IS NULL OR t.priority = :priority) "
            + "AND (:category IS NULL OR LOWER(t.category) = LOWER(:category))")
    Page<Ticket> search(@Param("status") TicketStatus status,
                        @Param("priority") TicketPriority priority,
                        @Param("category") String category,
                        Pageable pageable);

    @Query("SELECT t.status, COUNT(t) FROM Ticket t GROUP BY t.status")
    List<Object[]> countByStatus();
}
