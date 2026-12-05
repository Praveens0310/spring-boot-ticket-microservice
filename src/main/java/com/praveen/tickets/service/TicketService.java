package com.praveen.tickets.service;

import com.praveen.tickets.dto.TicketRequest;
import com.praveen.tickets.dto.TicketResponse;
import com.praveen.tickets.model.Ticket;
import com.praveen.tickets.model.TicketPriority;
import com.praveen.tickets.model.TicketStatus;
import com.praveen.tickets.repository.TicketRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Business logic for tickets. Owns the status-transition rules:
 *
 * <pre>
 * OPEN        -> IN_PROGRESS, CLOSED
 * IN_PROGRESS -> RESOLVED, OPEN (reopen)
 * RESOLVED    -> CLOSED, IN_PROGRESS (reopen)
 * CLOSED      -> (terminal, no outgoing transitions)
 * </pre>
 *
 * A transition to the ticket's current status is a no-op and is allowed.
 */
@Service
@Transactional
public class TicketService {

    private static final Map<TicketStatus, Set<TicketStatus>> ALLOWED_TRANSITIONS =
            new EnumMap<>(TicketStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(TicketStatus.OPEN,
                EnumSet.of(TicketStatus.IN_PROGRESS, TicketStatus.CLOSED));
        ALLOWED_TRANSITIONS.put(TicketStatus.IN_PROGRESS,
                EnumSet.of(TicketStatus.RESOLVED, TicketStatus.OPEN));
        ALLOWED_TRANSITIONS.put(TicketStatus.RESOLVED,
                EnumSet.of(TicketStatus.CLOSED, TicketStatus.IN_PROGRESS));
        ALLOWED_TRANSITIONS.put(TicketStatus.CLOSED, EnumSet.noneOf(TicketStatus.class));
    }

    private final TicketRepository repository;

    public TicketService(TicketRepository repository) {
        this.repository = repository;
    }

    public TicketResponse create(TicketRequest request) {
        Ticket ticket = new Ticket(
                request.title(),
                request.description(),
                request.reporterEmail(),
                request.priority() != null ? request.priority() : TicketPriority.MEDIUM,
                request.category() != null && !request.category().isBlank()
                        ? request.category().trim() : "general"
        );
        return TicketResponse.from(repository.save(ticket));
    }

    @Transactional(readOnly = true)
    public TicketResponse getById(Long id) {
        return TicketResponse.from(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public Page<TicketResponse> list(TicketStatus status, TicketPriority priority,
                                     String category, Pageable pageable) {
        return repository.search(status, priority, category, pageable)
                .map(TicketResponse::from);
    }

    public TicketResponse update(Long id, TicketRequest request) {
        Ticket ticket = findOrThrow(id);
        ticket.setTitle(request.title());
        ticket.setDescription(request.description());
        ticket.setReporterEmail(request.reporterEmail());
        if (request.priority() != null) {
            ticket.setPriority(request.priority());
        }
        if (request.category() != null && !request.category().isBlank()) {
            ticket.setCategory(request.category().trim());
        }
        return TicketResponse.from(repository.save(ticket));
    }

    public TicketResponse changeStatus(Long id, TicketStatus newStatus) {
        Ticket ticket = findOrThrow(id);
        TicketStatus current = ticket.getStatus();
        if (newStatus != current && !ALLOWED_TRANSITIONS.get(current).contains(newStatus)) {
            throw new InvalidStatusTransitionException(current, newStatus);
        }
        ticket.setStatus(newStatus);
        return TicketResponse.from(repository.save(ticket));
    }

    public void delete(Long id) {
        repository.delete(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public Map<String, Long> statsByStatus() {
        Map<String, Long> stats = new HashMap<>();
        for (TicketStatus status : TicketStatus.values()) {
            stats.put(status.name(), 0L);
        }
        for (Object[] row : repository.countByStatus()) {
            stats.put(((TicketStatus) row[0]).name(), (Long) row[1]);
        }
        stats.put("TOTAL", repository.count());
        return stats;
    }

    private Ticket findOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new TicketNotFoundException(id));
    }
}
