package com.praveen.tickets;

import com.praveen.tickets.dto.TicketRequest;
import com.praveen.tickets.dto.TicketResponse;
import com.praveen.tickets.model.TicketPriority;
import com.praveen.tickets.model.TicketStatus;
import com.praveen.tickets.repository.TicketRepository;
import com.praveen.tickets.service.InvalidStatusTransitionException;
import com.praveen.tickets.service.TicketNotFoundException;
import com.praveen.tickets.service.TicketService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Service-level tests of the status-transition rules against the real
 * JPA repository (in-memory H2). No HTTP layer involved.
 */
@DataJpaTest
@Import(TicketService.class)
class TicketServiceTest {

    @Autowired
    private TicketService service;

    @Autowired
    private TicketRepository repository;

    private TicketResponse create() {
        return service.create(new TicketRequest(
                "Printer not working",
                "Office printer jams on every second page.",
                "ops@example.com",
                TicketPriority.MEDIUM,
                "technical"));
    }

    @Test
    void create_startsOpenWithDefaults() {
        TicketResponse created = service.create(new TicketRequest(
                "Title", "Description.", "a@example.com", null, null));
        assertEquals(TicketStatus.OPEN, created.status());
        assertEquals(TicketPriority.MEDIUM, created.priority());
        assertEquals("general", created.category());
    }

    @Test
    void reopen_inProgressBackToOpen_isAllowed() {
        TicketResponse created = create();
        service.changeStatus(created.id(), TicketStatus.IN_PROGRESS);
        TicketResponse reopened = service.changeStatus(created.id(), TicketStatus.OPEN);
        assertEquals(TicketStatus.OPEN, reopened.status());
    }

    @Test
    void reopen_resolvedBackToInProgress_isAllowed() {
        TicketResponse created = create();
        service.changeStatus(created.id(), TicketStatus.IN_PROGRESS);
        service.changeStatus(created.id(), TicketStatus.RESOLVED);
        TicketResponse reopened = service.changeStatus(created.id(), TicketStatus.IN_PROGRESS);
        assertEquals(TicketStatus.IN_PROGRESS, reopened.status());
    }

    @Test
    void illegal_openToResolved_throws() {
        TicketResponse created = create();
        InvalidStatusTransitionException ex = assertThrows(
                InvalidStatusTransitionException.class,
                () -> service.changeStatus(created.id(), TicketStatus.RESOLVED));
        assertEquals("Invalid status transition: OPEN -> RESOLVED", ex.getMessage());
        // state unchanged
        assertEquals(TicketStatus.OPEN, service.getById(created.id()).status());
    }

    @Test
    void illegal_inProgressToClosed_throws() {
        TicketResponse created = create();
        service.changeStatus(created.id(), TicketStatus.IN_PROGRESS);
        assertThrows(InvalidStatusTransitionException.class,
                () -> service.changeStatus(created.id(), TicketStatus.CLOSED));
    }

    @Test
    void sameStatus_isANoOp() {
        TicketResponse created = create();
        TicketResponse same = service.changeStatus(created.id(), TicketStatus.OPEN);
        assertEquals(TicketStatus.OPEN, same.status());
    }

    @Test
    void getById_missing_throwsNotFound() {
        assertThrows(TicketNotFoundException.class, () -> service.getById(99999L));
    }

    @Test
    void stats_countsEachStatusAndTotal() {
        create();
        TicketResponse second = create();
        service.changeStatus(second.id(), TicketStatus.CLOSED);
        assertEquals(1L, service.statsByStatus().get("OPEN"));
        assertEquals(1L, service.statsByStatus().get("CLOSED"));
        assertEquals(2L, service.statsByStatus().get("TOTAL"));
    }

    @Test
    void delete_removesTicket() {
        TicketResponse created = create();
        service.delete(created.id());
        assertEquals(0, repository.count());
        assertThrows(TicketNotFoundException.class, () -> service.getById(created.id()));
    }
}
