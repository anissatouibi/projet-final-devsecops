package com.example.incidenttracker.dto;

import com.example.incidenttracker.model.Severity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corps de la requête de création d'un incident. */
public record CreateIncidentRequest(
        @NotBlank(message = "le titre est obligatoire")
        @Size(max = CreateIncidentRequest.TITLE_MAX, message = "le titre ne doit pas dépasser {max} caractères")
        String title,

        @Size(max = CreateIncidentRequest.DESCRIPTION_MAX, message = "la description ne doit pas dépasser {max} caractères")
        String description,

        @NotNull(message = "la sévérité est obligatoire (LOW, MEDIUM, HIGH, CRITICAL)")
        Severity severity) {

    public static final int TITLE_MAX = 100;
    public static final int DESCRIPTION_MAX = 2000;
}
