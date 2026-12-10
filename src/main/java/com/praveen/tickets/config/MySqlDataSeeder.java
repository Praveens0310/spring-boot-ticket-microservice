package com.praveen.tickets.config;

import com.praveen.tickets.model.Ticket;
import com.praveen.tickets.model.TicketPriority;
import com.praveen.tickets.repository.TicketRepository;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Runs only on the {@code mysql} profile. Seeds a small set of sample
 * tickets into MySQL the first time the service starts against an empty
 * table, and logs proof that Hibernate is the JPA provider in use.
 *
 * <p>Sample data only — this is a lab project, not production data.</p>
 */
@Component
@Profile("mysql")
public class MySqlDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(MySqlDataSeeder.class);

    private final TicketRepository repository;
    private final EntityManagerFactory entityManagerFactory;

    public MySqlDataSeeder(TicketRepository repository,
                           EntityManagerFactory entityManagerFactory) {
        this.repository = repository;
        this.entityManagerFactory = entityManagerFactory;
    }

    @Override
    public void run(String... args) {
        SessionFactory sessionFactory = entityManagerFactory.unwrap(SessionFactory.class);
        log.info("JPA provider: Hibernate SessionFactory [{}], dialect [{}]",
                sessionFactory.getClass().getName(),
                sessionFactory.getProperties().get("hibernate.dialect"));

        if (repository.count() > 0) {
            log.info("MySQL tickets table already has {} rows, skipping seed.",
                    repository.count());
            return;
        }

        repository.save(new Ticket(
                "Login page returns 500",
                "Users see a 500 error after submitting the login form.",
                "user@example.com", TicketPriority.HIGH, "billing"));
        repository.save(new Ticket(
                "Password reset email never arrives",
                "Reset emails are not delivered to Gmail addresses.",
                "support@example.com", TicketPriority.MEDIUM, "account"));
        repository.save(new Ticket(
                "Dashboard charts load slowly",
                "Charts take over 10 seconds to render on first load.",
                "analyst@example.com", TicketPriority.LOW, "performance"));
        repository.save(new Ticket(
                "Export to CSV produces empty file",
                "CSV export downloads a 0-byte file for large date ranges.",
                "ops@example.com", TicketPriority.HIGH, "reporting"));
        repository.save(new Ticket(
                "Mobile app crashes on checkout",
                "Android app closes when the user taps Pay Now.",
                "mobile@example.com", TicketPriority.HIGH, "mobile"));

        log.info("Seeded {} sample tickets into MySQL.", repository.count());
    }
}
