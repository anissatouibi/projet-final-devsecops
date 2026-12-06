package com.example.incidenttracker.dto;

import com.example.incidenttracker.model.Status;
import jakarta.validation.constraints.NotNull;

/** Corps de la requête de modification du statut d'un incident. */
public record UpdateStatusRequest(
        @NotNull(message = "le statut est obligatoire (OPEN, IN_PROGRESS, RESOLVED)")
        Status status) {
}
