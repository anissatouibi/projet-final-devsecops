package com.example.incidenttracker;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.incidenttracker.repository.IncidentRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Tests d'intégration : contexte Spring complet + MockMvc. */
@SpringBootTest
class IncidentApiIT {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private IncidentRepository repository;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        repository.deleteAll();
    }

    private long createIncident(String title, String severity) throws Exception {
        String body = """
                {"title": "%s", "description": "Détecté par le SIEM", "severity": "%s"}
                """.formatted(title, severity);
        String json = mvc.perform(post("/api/incidents").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    // ---------- Accueil ----------

    @Test
    void homeReturnsTextMessage() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN))
                .andExpect(content().string(containsString("Incident Tracker")));
    }

    // ---------- Cas normaux ----------

    @Test
    void createReturns201WithLocationAndBody() throws Exception {
        mvc.perform(post("/api/incidents").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Ransomware\",\"description\":\"Poste RH chiffré\",\"severity\":\"CRITICAL\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/incidents/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Ransomware"))
                .andExpect(jsonPath("$.description").value("Poste RH chiffré"))
                .andExpect(jsonPath("$.severity").value("CRITICAL"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    void listReturnsAllIncidents() throws Exception {
        createIncident("A", "LOW");
        createIncident("B", "HIGH");

        mvc.perform(get("/api/incidents"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void listFiltersBySeverity() throws Exception {
        createIncident("A", "LOW");
        createIncident("B", "HIGH");
        createIncident("C", "HIGH");

        mvc.perform(get("/api/incidents").param("severity", "HIGH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].severity", not(hasItem("LOW"))));
    }

    @Test
    void getByIdReturnsIncident() throws Exception {
        long id = createIncident("Fuite de données", "HIGH");

        mvc.perform(get("/api/incidents/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Fuite de données"));
    }

    @Test
    void updateStatusChangesStatus() throws Exception {
        long id = createIncident("A", "MEDIUM");

        mvc.perform(patch("/api/incidents/{id}/status", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mvc.perform(get("/api/incidents/{id}", id))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void deleteReturns204ThenIncidentIsGone() throws Exception {
        long id = createIncident("A", "LOW");

        mvc.perform(delete("/api/incidents/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/incidents/{id}", id)).andExpect(status().isNotFound());
    }

    // ---------- Cas d'erreur : 404 ----------

    @Test
    void getUnknownIdReturns404() throws Exception {
        mvc.perform(get("/api/incidents/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Incident 999 introuvable"))
                .andExpect(jsonPath("$.path").value("/api/incidents/999"));
    }

    @Test
    void updateStatusUnknownIdReturns404() throws Exception {
        mvc.perform(patch("/api/incidents/999/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteUnknownIdReturns404() throws Exception {
        mvc.perform(delete("/api/incidents/999")).andExpect(status().isNotFound());
    }

    // ---------- Cas d'erreur : 400 ----------

    @Test
    void createWithoutTitleReturns400() throws Exception {
        mvc.perform(post("/api/incidents").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"severity\":\"LOW\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details[0]").value(containsString("title")));
    }

    @Test
    void createWithBlankTitleReturns400() throws Exception {
        mvc.perform(post("/api/incidents").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"   \",\"severity\":\"LOW\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createWithTooLongTitleReturns400() throws Exception {
        String longTitle = "x".repeat(101);
        mvc.perform(post("/api/incidents").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + longTitle + "\",\"severity\":\"LOW\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]").value(containsString("100")));
    }

    @Test
    void createWithTooLongDescriptionReturns400() throws Exception {
        String longDescription = "x".repeat(2001);
        mvc.perform(post("/api/incidents").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"A\",\"description\":\"" + longDescription + "\",\"severity\":\"LOW\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createWithoutSeverityReturns400() throws Exception {
        mvc.perform(post("/api/incidents").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"A\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]").value(containsString("severity")));
    }

    @Test
    void createWithUnknownSeverityReturns400() throws Exception {
        mvc.perform(post("/api/incidents").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"A\",\"severity\":\"APOCALYPSE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("illisible")));
    }

    @Test
    void createWithMalformedJsonReturns400() throws Exception {
        mvc.perform(post("/api/incidents").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(not(containsString("Exception"))));
    }

    @Test
    void updateStatusWithoutStatusReturns400() throws Exception {
        long id = createIncident("A", "LOW");

        mvc.perform(patch("/api/incidents/{id}/status", id).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void listWithUnknownSeverityFilterReturns400() throws Exception {
        mvc.perform(get("/api/incidents").param("severity", "FOO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("severity")));
    }

    @Test
    void nonNumericIdReturns400() throws Exception {
        mvc.perform(get("/api/incidents/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("id")));
    }

    // ---------- Actuator ----------

    @Test
    void healthEndpointIsUp() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void infoEndpointIsExposed() throws Exception {
        mvc.perform(get("/actuator/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.app.name").value("incidenttracker"));
    }

    @Test
    void prometheusEndpointExposesApplicationTag() throws Exception {
        mvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("application=\"incidenttracker\"")));
    }

    @Test
    void sensitiveActuatorEndpointsAreNotExposed() throws Exception {
        for (String endpoint : new String[] {"env", "beans", "configprops", "heapdump", "loggers", "metrics"}) {
            mvc.perform(get("/actuator/" + endpoint)).andExpect(status().isNotFound());
        }
    }
}
