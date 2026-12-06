package com.example.incidenttracker.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.incidenttracker.model.Incident;
import com.example.incidenttracker.model.Severity;
import com.example.incidenttracker.model.Status;
import java.time.Instant;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class IncidentRepositoryTest {

    private final IncidentRepository repository = new IncidentRepository();

    private Incident create(String title) {
        return repository.create(id -> new Incident(id, title, "", Severity.LOW, Status.OPEN, Instant.EPOCH));
    }

    @Test
    void createStoresAndFindsIncident() {
        Incident incident = create("A");

        assertThat(repository.findById(incident.id())).contains(incident);
        assertThat(repository.findById(12345)).isEmpty();
    }

    @Test
    void deleteByIdReportsWhetherSomethingWasRemoved() {
        Incident incident = create("A");

        assertThat(repository.deleteById(incident.id())).isTrue();
        assertThat(repository.deleteById(incident.id())).isFalse();
    }

    @Test
    void deleteAllEmptiesStore() {
        create("A");
        create("B");

        repository.deleteAll();

        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    void concurrentCreationsProduceUniqueIds() {
        IntStream.range(0, 1000).parallel().forEach(i -> create("T" + i));

        assertThat(repository.findAll()).hasSize(1000)
                .extracting(Incident::id).doesNotHaveDuplicates().isSorted();
    }
}
