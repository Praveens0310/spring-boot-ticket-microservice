package com.praveen.tickets.dto;

import com.praveen.tickets.model.Ticket;
import com.praveen.tickets.model.TicketPriority;
import com.praveen.tickets.model.TicketStatus;

import java.time.LocalDateTime;

/** Outgoing representation of a ticket. */
public record TicketResponse(
        Long id,
        String title,
        String description,
        String reporterEmail,
        TicketStatus status,
        TicketPriority priority,
        String category,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static TicketResponse from(Ticket ticket) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getReporterEmail(),
                ticket.getStatus(),
                ticket.getPriority(),
                ticket.getCategory(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }
}
