package com.praveen.tickets.dto;

import com.praveen.tickets.model.TicketPriority;
import com.praveen.tickets.model.TicketStatus;
import jakarta.validation.constraints.NotNull;

/** Payload for the status-transition endpoint. */
public record StatusChangeRequest(
        @NotNull(message = "status must not be null")
        TicketStatus status
) {
}
