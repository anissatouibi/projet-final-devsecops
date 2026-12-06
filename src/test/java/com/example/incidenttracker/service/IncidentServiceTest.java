package com.example.incidenttracker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.incidenttracker.dto.CreateIncidentRequest;
import com.example.incidenttracker.model.Incident;
import com.example.incidenttracker.model.Severity;
import com.example.incidenttracker.model.Status;
import com.example.incidenttracker.repository.IncidentRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class IncidentServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-15T10:00:00Z");

    private IncidentService service;

    @BeforeEach
    void setUp() {
        service = new IncidentService(new IncidentRepository(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void createAssignsIdOpenStatusAndCreationDate() {
        Incident incident = service.create(new CreateIncidentRequest("  Phishing  ", " Mail suspect ", Severity.HIGH));

        assertThat(incident.id()).isEqualTo(1L);
        assertThat(incident.title()).isEqualTo("Phishing");
        assertThat(incident.description()).isEqualTo("Mail suspect");
        assertThat(incident.severity()).isEqualTo(Severity.HIGH);
        assertThat(incident.status()).isEqualTo(Status.OPEN);
        assertThat(incident.createdAt()).isEqualTo(NOW);
    }

    @Test
    void createWithoutDescriptionStoresEmptyString() {
        Incident incident = service.create(new CreateIncidentRequest("Scan de ports", null, Severity.LOW));

        assertThat(incident.description()).isEmpty();
    }

    @Test
    void createGeneratesDistinctIds() {
        Incident first = service.create(new CreateIncidentRequest("A", null, Severity.LOW));
        Incident second = service.create(new CreateIncidentRequest("B", null, Severity.LOW));

        assertThat(second.id()).isGreaterThan(first.id());
    }

    @Test
    void findAllWithoutFilterReturnsEverythingSortedById() {
        service.create(new CreateIncidentRequest("A", null, Severity.LOW));
        service.create(new CreateIncidentRequest("B", null, Severity.CRITICAL));

        assertThat(service.findAll(null)).extracting(Incident::title).containsExactly("A", "B");
    }

    @Test
    void findAllFiltersBySeverity() {
        service.create(new CreateIncidentRequest("A", null, Severity.LOW));
        service.create(new CreateIncidentRequest("B", null, Severity.CRITICAL));
        service.create(new CreateIncidentRequest("C", null, Severity.CRITICAL));

        assertThat(service.findAll(Severity.CRITICAL)).extracting(Incident::title).containsExactly("B", "C");
        assertThat(service.findAll(Severity.MEDIUM)).isEmpty();
    }

    @Test
    void findByIdReturnsIncident() {
        Incident created = service.create(new CreateIncidentRequest("A", null, Severity.LOW));

        assertThat(service.findById(created.id())).isEqualTo(created);
    }

    @Test
    void findByIdThrowsWhenMissing() {
        assertThatThrownBy(() -> service.findById(42))
                .isInstanceOf(IncidentNotFoundException.class)
                .hasMessage("Incident 42 introuvable");
    }

    @Test
    void updateStatusChangesOnlyStatus() {
        Incident created = service.create(new CreateIncidentRequest("A", "desc", Severity.MEDIUM));

        Incident updated = service.updateStatus(created.id(), Status.RESOLVED);

        assertThat(updated.status()).isEqualTo(Status.RESOLVED);
        assertThat(updated).usingRecursiveComparison().ignoringFields("status").isEqualTo(created);
        assertThat(service.findById(created.id()).status()).isEqualTo(Status.RESOLVED);
    }

    @Test
    void updateStatusThrowsWhenMissing() {
        assertThatThrownBy(() -> service.updateStatus(7, Status.IN_PROGRESS))
                .isInstanceOf(IncidentNotFoundException.class);
    }

    @Test
    void deleteRemovesIncident() {
        Incident created = service.create(new CreateIncidentRequest("A", null, Severity.LOW));

        service.delete(created.id());

        assertThat(service.findAll(null)).isEmpty();
    }

    @Test
    void deleteThrowsWhenMissing() {
        assertThatThrownBy(() -> service.delete(99)).isInstanceOf(IncidentNotFoundException.class);
    }
}
