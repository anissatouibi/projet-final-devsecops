# Incident Tracker

API REST de suivi d'incidents de sécurité, réalisée pour le projet final du module DevSecOps.

- Java 17, Maven, Spring Boot 4.1.3
- Stockage **en mémoire** (`ConcurrentHashMap`) : aucune base de données, les données sont perdues au redémarrage
- Supervision par Spring Boot Actuator + métriques Prometheus
- Couverture de code mesurée par JaCoCo (seuil minimal imposé : 80 % des lignes)

## Modèle de données

| Champ         | Type                                      | Remarque                              |
|---------------|-------------------------------------------|---------------------------------------|
| `id`          | entier                                    | attribué par le serveur               |
| `title`       | texte                                     | obligatoire, 100 caractères maximum   |
| `description` | texte                                     | facultatif, 2000 caractères maximum   |
| `severity`    | `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`       | obligatoire                           |
| `status`      | `OPEN`, `IN_PROGRESS`, `RESOLVED`         | `OPEN` à la création                  |
| `createdAt`   | date ISO-8601 (UTC)                       | attribuée par le serveur              |

## Endpoints

| Méthode  | URL                                  | Description                                | Réponses          |
|----------|--------------------------------------|--------------------------------------------|-------------------|
| `GET`    | `/`                                  | Message d'accueil (texte brut)             | 200               |
| `GET`    | `/api/incidents`                     | Liste des incidents                        | 200               |
| `GET`    | `/api/incidents?severity=HIGH`       | Liste filtrée par sévérité                 | 200, 400          |
| `GET`    | `/api/incidents/{id}`                | Détail d'un incident                       | 200, 400, 404     |
| `POST`   | `/api/incidents`                     | Création d'un incident                     | 201, 400          |
| `PATCH`  | `/api/incidents/{id}/status`         | Modification du statut                     | 200, 400, 404     |
| `DELETE` | `/api/incidents/{id}`                | Suppression                                | 204, 404          |
| `GET`    | `/actuator/health`                   | État de santé                              | 200               |
| `GET`    | `/actuator/info`                     | Informations sur l'application             | 200               |
| `GET`    | `/actuator/prometheus`               | Métriques au format Prometheus             | 200               |

Seuls ces trois endpoints Actuator sont exposés : `env`, `beans`, `heapdump`, etc. renvoient 404.
Toutes les métriques portent l'étiquette `application="incidenttracker"`.

### Format des erreurs

Les erreurs renvoient un JSON uniforme, sans trace de pile ni détail interne :

```json
{
  "timestamp": "2026-12-06T10:15:30Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Données invalides",
  "path": "/api/incidents",
  "details": ["title : le titre est obligatoire"]
}
```

- **400** : champ obligatoire manquant, titre ou description trop longs, sévérité ou statut inconnus,
  JSON mal formé, identifiant non numérique
- **404** : incident inexistant

## Exemples (curl)

```bash
# Créer un incident
curl -i -X POST http://localhost:8080/api/incidents \
  -H "Content-Type: application/json" \
  -d '{"title":"Tentative de phishing","description":"Mail frauduleux reçu par la compta","severity":"HIGH"}'

# Lister tous les incidents / seulement les critiques
curl http://localhost:8080/api/incidents
curl "http://localhost:8080/api/incidents?severity=CRITICAL"

# Consulter un incident
curl http://localhost:8080/api/incidents/1

# Passer un incident en cours de traitement
curl -X PATCH http://localhost:8080/api/incidents/1/status \
  -H "Content-Type: application/json" -d '{"status":"IN_PROGRESS"}'

# Supprimer un incident
curl -X DELETE http://localhost:8080/api/incidents/1
```

## Lancer le projet

Prérequis : JDK 17 et Maven 3.9 ou plus récent (Docker pour la partie conteneur).

```bash
# Compiler, exécuter tous les tests et générer le rapport de couverture
mvn clean verify

# Lancer l'application en local (http://localhost:8080)
mvn spring-boot:run
# ou
java -jar target/incidenttracker.jar
```

### Tests et couverture

- `mvn test` : tests unitaires (`*Test.java`, plugin Surefire)
- `mvn verify` : tests unitaires + tests d'intégration MockMvc (`*IT.java`, plugin Failsafe),
  puis rapport JaCoCo et vérification du seuil de 80 %
- Rapport XML (pour SonarCloud) : `target/site/jacoco/jacoco.xml`
- Rapport HTML : `target/site/jacoco/index.html`

### Docker

Le Dockerfile copie le jar déjà construit : lancez `mvn clean verify` d'abord.

```bash
docker build -t incidenttracker:latest .
docker run --rm -p 8080:8080 incidenttracker:latest

# Analyse de vulnérabilités de l'image
trivy image --severity HIGH,CRITICAL --exit-code 1 incidenttracker:latest
```

L'image repose sur `eclipse-temurin:17-jre-alpine` (JRE seul) avec les correctifs Alpine appliqués
(`apk upgrade`). L'application tourne sous un utilisateur non-root et l'image comporte un `HEALTHCHECK`.

## Structure

```
src/main/java/com/example/incidenttracker/
├── IncidentTrackerApplication.java   classe principale
├── model/        Incident, Severity, Status
├── dto/          CreateIncidentRequest, UpdateStatusRequest (validation)
├── repository/   IncidentRepository (ConcurrentHashMap)
├── service/      IncidentService, IncidentNotFoundException
└── web/          IncidentController, HomeController, GlobalExceptionHandler, ErrorResponse
```

## Sécurité

- Aucun secret, mot de passe ou jeton dans le code ni dans la configuration
- Validation systématique des entrées (Jakarta Bean Validation)
- Messages d'erreur sans détail interne (`server.error.include-stacktrace=never`)
- Exposition minimale d'Actuator (health, info, prometheus)
- Conteneur non-root, image JRE minimale, dépendances réduites au strict nécessaire
