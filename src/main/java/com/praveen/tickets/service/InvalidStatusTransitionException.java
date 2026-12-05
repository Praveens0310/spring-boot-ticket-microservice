package com.praveen.tickets.service;

import com.praveen.tickets.model.TicketStatus;

/** Thrown when a status change violates the transition rules. Mapped to HTTP 400. */
public class InvalidStatusTransitionException extends RuntimeException {
    public InvalidStatusTransitionException(TicketStatus from, TicketStatus to) {
        super("Invalid status transition: " + from + " -> " + to);
    }
}
