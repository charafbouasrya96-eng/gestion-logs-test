package ma.gestionlogs.repository;

import java.time.Instant;
import java.util.List;

import ma.gestionlogs.model.Anomaly;
import ma.gestionlogs.model.AnomalyLevel;

/**
 * Contrat de stockage des anomalies detectees.
 */
public interface AnomalyRepository {

    void save(Anomaly anomaly);

    List<Anomaly> findAll();

    List<Anomaly> findByLevel(AnomalyLevel level);

    List<Anomaly> findByHostname(String hostname);

    List<Anomaly> findByPeriod(Instant from, Instant to);

    /** Une anomalie par son identifiant, ou null si elle n'existe pas. */
    Anomaly findById(String id);
}