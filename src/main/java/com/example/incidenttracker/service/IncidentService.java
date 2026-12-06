package com.example.incidenttracker.service;

import com.example.incidenttracker.dto.CreateIncidentRequest;
import com.example.incidenttracker.model.Incident;
import com.example.incidenttracker.model.Severity;
import com.example.incidenttracker.model.Status;
import com.example.incidenttracker.repository.IncidentRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/** Logique métier de gestion des incidents. */
@Service
public class IncidentService {

    private final IncidentRepository repository;
    private final Clock clock;

    @Autowired
    public IncidentService(IncidentRepository repository) {
        this(repository, Clock.systemUTC());
    }

    IncidentService(IncidentRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /** Liste les incidents, éventuellement filtrés par sévérité (null = pas de filtre). */
    public List<Incident> findAll(Severity severity) {
        List<Incident> all = repository.findAll();
        if (severity == null) {
            return all;
        }
        return all.stream().filter(i -> i.severity() == severity).toList();
    }

    public Incident findById(long id) {
        return repository.findById(id).orElseThrow(() -> new IncidentNotFoundException(id));
    }

    public Incident create(CreateIncidentRequest request) {
        Instant now = Instant.now(clock);
        String description = request.description() == null ? "" : request.description().strip();
        return repository.create(id -> new Incident(
                id,
                request.title().strip(),
                description,
                request.severity(),
                Status.OPEN,
                now));
    }

    public Incident updateStatus(long id, Status status) {
        Incident updated = findById(id).withStatus(status);
        return repository.save(updated);
    }

    public void delete(long id) {
        if (!repository.deleteById(id)) {
            throw new IncidentNotFoundException(id);
        }
    }
}
