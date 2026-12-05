package com.praveen.tickets.dto;

import com.praveen.tickets.model.TicketPriority;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Incoming payload for creating / fully updating a ticket. Status is never set directly — it changes only through the status-transition endpoint. */
public record TicketRequest(
        @NotBlank(message = "title must not be blank")
        @Size(max = 200, message = "title must be at most 200 characters")
        String title,

        @NotBlank(message = "description must not be blank")
        @Size(max = 2000, message = "description must be at most 2000 characters")
        String description,

        @NotBlank(message = "reporterEmail must not be blank")
        @Email(message = "reporterEmail must be a valid email address")
        String reporterEmail,

        TicketPriority priority,

        @Size(max = 100, message = "category must be at most 100 characters")
        String category
) {
}
