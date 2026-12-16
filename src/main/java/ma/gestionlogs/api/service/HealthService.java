package ma.gestionlogs.api.service;

import java.time.Instant;
import java.util.function.Supplier;

import ma.gestionlogs.api.dto.HealthStatus;

public class HealthService {

    private final Supplier<Boolean> mongoPing;

    public HealthService(Supplier<Boolean> mongoPing) {
        this.mongoPing = mongoPing;
    }

    public HealthStatus check() {
        boolean mongoUp = mongoPing.get();
        return new HealthStatus(
                "UP",
                mongoUp ? "UP" : "DOWN",
                Instant.now().toString());
    }
}