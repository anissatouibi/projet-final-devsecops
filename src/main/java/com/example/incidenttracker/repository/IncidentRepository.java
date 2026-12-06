package com.example.incidenttracker.repository;

import com.example.incidenttracker.model.Incident;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongFunction;
import org.springframework.stereotype.Repository;

/** Stockage en mémoire, thread-safe, des incidents (aucune base de données). */
@Repository
public class IncidentRepository {

    private final Map<Long, Incident> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    /** Crée et enregistre un incident en lui attribuant un nouvel identifiant. */
    public Incident create(LongFunction<Incident> factory) {
        Incident incident = factory.apply(sequence.incrementAndGet());
        store.put(incident.id(), incident);
        return incident;
    }

    public Incident save(Incident incident) {
        store.put(incident.id(), incident);
        return incident;
    }

    public Optional<Incident> findById(long id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Incident> findAll() {
        return store.values().stream()
                .sorted(Comparator.comparingLong(Incident::id))
                .toList();
    }

    public boolean deleteById(long id) {
        return store.remove(id) != null;
    }

    public void deleteAll() {
        store.clear();
    }
}
