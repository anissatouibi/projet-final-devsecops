package com.example.incidenttracker.model;

import java.time.Instant;

/**
 * Incident de sécurité. Objet immuable : un changement de statut produit une nouvelle instance.
 */
public record Incident(
        long id,
        String title,
        String description,
        Severity severity,
        Status status,
        Instant createdAt) {

    public Incident withStatus(Status newStatus) {
        return new Incident(id, title, description, severity, newStatus, createdAt);
    }
}
