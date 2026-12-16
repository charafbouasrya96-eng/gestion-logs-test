package ma.gestionlogs.repository;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import ma.gestionlogs.model.Anomaly;
import ma.gestionlogs.model.AnomalyLevel;

public class InMemoryAnomalyRepository implements AnomalyRepository {

    private final Map<String, Anomaly> anomalies = new ConcurrentHashMap<>();

    @Override
    public void save(Anomaly anomaly) {
        if (anomaly == null) {
            throw new IllegalArgumentException("save : l'anomalie est null");
        }
        anomalies.put(anomaly.getId(), anomaly);
    }

    @Override
    public List<Anomaly> findAll() {
        return rechercher(a -> true);
    }

    @Override
    public List<Anomaly> findByLevel(AnomalyLevel level) {
        return rechercher(a -> a.getLevel() == level);
    }

    @Override
    public List<Anomaly> findByHostname(String hostname) {
        return rechercher(a -> hostname != null && hostname.equals(a.getHostname()));
    }

    @Override
    public List<Anomaly> findByPeriod(Instant from, Instant to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("findByPeriod : from et to sont obligatoires");
        }
        return rechercher(a -> {
            Instant t = a.getDetectedAt();
            return t != null && !t.isBefore(from) && t.isBefore(to);
        });
    }

    @Override
    public Anomaly findById(String id) {
        if (id == null) {
            return null;
        }
        return anomalies.get(id);
    }

    private List<Anomaly> rechercher(Predicate<Anomaly> filtre) {
        return anomalies.values().stream()
                .filter(filtre)
                .sorted(Comparator.comparing(Anomaly::getDetectedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
    }
}