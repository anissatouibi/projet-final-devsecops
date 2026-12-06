# Image d'exécution minimale : JRE 17 seul (pas de JDK, pas de Maven) sur Alpine.
# Le jar est construit au préalable par "mvn clean verify" (target/incidenttracker.jar).
FROM eclipse-temurin:17-jre-alpine

# Applique les derniers correctifs de sécurité des paquets Alpine
RUN apk upgrade --no-cache

# Utilisateur système dédié, non-root, sans shell de connexion
RUN addgroup -S app && adduser -S -G app -H -s /sbin/nologin app

WORKDIR /app

COPY --chown=app:app target/incidenttracker.jar app.jar

USER app

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=3s --start-period=30s --retries=3 \
  CMD wget -qO- http://127.0.0.1:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
