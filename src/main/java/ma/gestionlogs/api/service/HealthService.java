package ma.gestionlogs.api.service;

import java.time.Instant;

import ma.gestionlogs.api.dto.HealthStatus;
import ma.gestionlogs.repository.MongoConnection;

public class HealthService {

    private final MongoConnection mongo;

    public HealthService(MongoConnection mongo) {
        this.mongo = mongo;
    }

    public HealthStatus check() {
        boolean mongoUp = mongo.ping();
        return new HealthStatus(
                "UP",
                mongoUp ? "UP" : "DOWN",
                Instant.now().toString());
    }
}