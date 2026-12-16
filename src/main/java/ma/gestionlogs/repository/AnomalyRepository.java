package ma.gestionlogs.repository;

import java.time.Instant;
import java.util.List;

import ma.gestionlogs.model.Anomaly;
import ma.gestionlogs.model.AnomalyLevel;

/**
 * Contrat de stockage des anomalies detectees.
 * Les noms des methodes sont en anglais : l'API REST (phase 3) les reutilisera
 * telles quelles, ne pas les renommer sans prevenir.
 */
public interface AnomalyRepository {

    /**
     * Enregistre une anomalie. Si une anomalie avec le meme identifiant existe deja,
     * elle est remplacee (pas de doublon quand on re-analyse la meme fenetre).
     */
    void save(Anomaly anomaly);

    /** Toutes les anomalies, de la plus recente a la plus ancienne (selon detectedAt). */
    List<Anomaly> findAll();

    /** Anomalies d'un niveau donne, de la plus recente a la plus ancienne. */
    List<Anomaly> findByLevel(AnomalyLevel level);

    /** Anomalies d'une machine, de la plus recente a la plus ancienne. */
    List<Anomaly> findByHostname(String hostname);

    /**
     * Anomalies detectees entre from (inclus) et to (exclu), de la plus recente
     * a la plus ancienne. La periode porte sur detectedAt.
     */
    List<Anomaly> findByPeriod(Instant from, Instant to);
}