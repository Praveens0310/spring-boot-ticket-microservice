package com.praveen.tickets;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.praveen.tickets.dto.TicketRequest;
import com.praveen.tickets.model.TicketPriority;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end HTTP tests of the ticket API against the real Spring context
 * and an in-memory H2 database. Each test rolls its data back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TicketControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String BASE = "/api/tickets";

    private TicketRequest validRequest() {
        return new TicketRequest(
                "Login page returns 500",
                "Users see a 500 error after submitting the login form.",
                "user@example.com",
                TicketPriority.HIGH,
                "billing"
        );
    }

    private long createTicket() throws Exception {
        String body = mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("id").asLong();
    }

    @Test
    void createTicket_returns201WithOpenStatus() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.category").value("billing"))
                .andExpect(jsonPath("$.title").value("Login page returns 500"))
                .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void createTicket_defaultsPriorityAndCategoryWhenAbsent() throws Exception {
        TicketRequest request = new TicketRequest(
                "Missing priority", "No priority or category given.",
                "user@example.com", null, null);
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.category").value("general"));
    }

    @Test
    void createTicket_blankTitle_returns400WithFieldError() throws Exception {
        TicketRequest request = new TicketRequest(
                "   ", "Description present.", "user@example.com", null, null);
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]").value(containsString("title")));
    }

    @Test
    void createTicket_badEmail_returns400() throws Exception {
        TicketRequest request = new TicketRequest(
                "Title", "Description present.", "not-an-email", null, null);
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]").value(containsString("reporterEmail")));
    }

    @Test
    void createTicket_missingDescription_returns400() throws Exception {
        TicketRequest request = new TicketRequest(
                "Title", "", "user@example.com", null, null);
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getTicket_returnsTicket() throws Exception {
        long id = createTicket();
        mockMvc.perform(get(BASE + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void getMissingTicket_returns404() throws Exception {
        mockMvc.perform(get(BASE + "/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(containsString("99999")));
    }

    @Test
    void listTickets_filtersByStatusAndPriority() throws Exception {
        createTicket(); // HIGH, billing, OPEN
        createTicket(); // HIGH, billing, OPEN
        mockMvc.perform(get(BASE).param("status", "OPEN").param("priority", "HIGH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(2));
        mockMvc.perform(get(BASE).param("status", "RESOLVED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void listTickets_paginates() throws Exception {
        for (int i = 0; i < 5; i++) {
            createTicket();
        }
        mockMvc.perform(get(BASE).param("page", "0").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));
        mockMvc.perform(get(BASE).param("page", "2").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));
    }

    @Test
    void updateTicket_changesEditableFieldsButNotStatus() throws Exception {
        long id = createTicket();
        TicketRequest update = new TicketRequest(
                "Updated title", "Updated description.", "other@example.com",
                TicketPriority.LOW, "technical");
        mockMvc.perform(put(BASE + "/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated title"))
                .andExpect(jsonPath("$.priority").value("LOW"))
                .andExpect(jsonPath("$.category").value("technical"))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void updateMissingTicket_returns404() throws Exception {
        mockMvc.perform(put(BASE + "/99999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isNotFound());
    }

    @Test
    void statusTransition_openToInProgress_isAllowed() throws Exception {
        long id = createTicket();
        mockMvc.perform(patch(BASE + "/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void statusTransition_openToResolved_isRejected400() throws Exception {
        long id = createTicket();
        mockMvc.perform(patch(BASE + "/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid status transition: OPEN -> RESOLVED"));
        // the ticket must still be OPEN after the rejected move
        mockMvc.perform(get(BASE + "/" + id))
                .andExpect(jsonPath("$.status").value("OPEN"));
    }

    @Test
    void statusTransition_fullLifecycle_openToClosed() throws Exception {
        long id = createTicket();
        mockMvc.perform(patch(BASE + "/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(patch(BASE + "/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));
        mockMvc.perform(patch(BASE + "/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void statusTransition_closedIsTerminal() throws Exception {
        long id = createTicket();
        mockMvc.perform(patch(BASE + "/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(patch(BASE + "/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"OPEN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid status transition: CLOSED -> OPEN"));
    }

    @Test
    void statusTransition_unknownStatusValue_returns400() throws Exception {
        long id = createTicket();
        mockMvc.perform(patch(BASE + "/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DONE\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteTicket_returns204AndSubsequentGetIs404() throws Exception {
        long id = createTicket();
        mockMvc.perform(delete(BASE + "/" + id))
                .andExpect(status().isNoContent());
        mockMvc.perform(get(BASE + "/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void stats_returnsCountsByStatus() throws Exception {
        createTicket();
        createTicket();
        mockMvc.perform(get(BASE + "/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.OPEN").value(2))
                .andExpect(jsonPath("$.TOTAL").value(2))
                .andExpect(jsonPath("$.CLOSED").value(0));
    }
}
