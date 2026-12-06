package com.example.incidenttracker.service;

/** Levée lorsqu'aucun incident ne correspond à l'identifiant demandé. */
public class IncidentNotFoundException extends RuntimeException {

    public IncidentNotFoundException(long id) {
        super("Incident " + id + " introuvable");
    }
}
