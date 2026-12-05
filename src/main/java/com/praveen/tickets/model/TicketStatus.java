package com.praveen.tickets.model;

/** Lifecycle of a support ticket. CLOSED is terminal. */
public enum TicketStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED
}
