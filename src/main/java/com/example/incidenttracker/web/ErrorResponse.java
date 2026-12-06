package com.example.incidenttracker.web;

import java.time.Instant;
import java.util.List;

/** Format uniforme des réponses d'erreur de l'API. */
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<String> details) {
}
