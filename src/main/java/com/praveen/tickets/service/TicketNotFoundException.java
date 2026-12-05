package com.praveen.tickets.service;

/** Thrown when a ticket id does not exist. Mapped to HTTP 404. */
public class TicketNotFoundException extends RuntimeException {
    public TicketNotFoundException(Long id) {
        super("Ticket not found with id: " + id);
    }
}
