package ma.gestionlogs.repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import org.bson.Document;
import org.bson.conversions.Bson;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.Sorts;

import ma.gestionlogs.model.Anomaly;
import ma.gestionlogs.model.AnomalyLevel;
import ma.gestionlogs.model.AnomalyType;

/**
 * Stockage MongoDB des anomalies (collection "anomalies").
 * Les Instant sont stockes en Date BSON, comme dans MongoLogRepository.
 * L'identifiant de l'anomalie sert de _id : sauvegarder deux fois la meme
 * anomalie met a jour le meme document (pas de doublon).
 */
public class MongoAnomalyRepository implements AnomalyRepository {

    private final MongoCollection<Document> collection;

    public MongoAnomalyRepository(MongoCollection<Document> collection) {
        this.collection = collection;
        try {
            collection.createIndex(Indexes.descending("detectedAt"));
            collection.createIndex(Indexes.ascending("level"));
            collection.createIndex(Indexes.ascending("hostname"));
        } catch (MongoException e) {
            // MongoDB injoignable au demarrage : on previent, on ne plante pas.
            System.err.println("[MONGODB] Impossible de creer les index des anomalies : " + e.getMessage());
        }
    }

    @Override
    public void save(Anomaly anomaly) {
        if (anomaly == null) {
            throw new IllegalArgumentException("save : l'anomalie est null");
        }
        try {
            // replaceOne + upsert : remplace le document de meme _id, ou le cree s'il n'existe pas.
            collection.replaceOne(
                    Filters.eq("_id", anomaly.getId()),
                    versDocument(anomaly),
                    new ReplaceOptions().upsert(true));
            System.out.println("[MONGODB] Anomalie enregistree : " + anomaly.getId());
        } catch (MongoException e) {
            // Une panne MongoDB ne doit jamais arreter l'analyse.
            System.err.println("[MONGODB] Echec de sauvegarde de l'anomalie : " + e.getMessage());
        }
    }

    @Override
    public List<Anomaly> findAll() {
        return rechercher(new Document());
    }

    @Override
    public List<Anomaly> findByLevel(AnomalyLevel level) {
        if (level == null) {
            return new ArrayList<>();
        }
        return rechercher(Filters.eq("level", level.name()));
    }

    @Override
    public List<Anomaly> findByHostname(String hostname) {
        return rechercher(Filters.eq("hostname", hostname));
    }

    @Override
    public List<Anomaly> findByPeriod(Instant from, Instant to) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("findByPeriod : from et to sont obligatoires");
        }
        // from inclus (gte), to exclu (lt), comme dans le contrat
        return rechercher(Filters.and(
                Filters.gte("detectedAt", Date.from(from)),
                Filters.lt("detectedAt", Date.from(to))));
    }

    /** Lit les documents qui verifient le filtre, du plus recent au plus ancien. */
    private List<Anomaly> rechercher(Bson filtre) {
        List<Anomaly> resultat = new ArrayList<>();
        for (Document doc : collection.find(filtre).sort(Sorts.descending("detectedAt"))) {
            resultat.add(depuisDocument(doc));
        }
        return resultat;
    }

    /** Anomaly -> document MongoDB. */
    private static Document versDocument(Anomaly a) {
        return new Document("_id", a.getId())
                .append("type", a.getType().name())
                .append("level", a.getLevel().name())
                .append("hostname", a.getHostname())
                .append("detectedAt", enDate(a.getDetectedAt()))
                .append("windowStart", enDate(a.getWindowStart()))
                .append("windowEnd", enDate(a.getWindowEnd()))
                .append("observedValue", a.getObservedValue())
                .append("baselineMean", a.getBaselineMean())
                .append("baselineStdDev", a.getBaselineStdDev())
                .append("zScore", a.getZScore())
                .append("score", a.getScore())
                .append("description", a.getDescription());
    }

    /** Document MongoDB -> Anomaly. */
    private static Anomaly depuisDocument(Document d) {
        return new Anomaly(
                AnomalyType.valueOf(d.getString("type")),
                AnomalyLevel.valueOf(d.getString("level")),
                d.getString("hostname"),
                enInstant(d.getDate("detectedAt")),
                enInstant(d.getDate("windowStart")),
                enInstant(d.getDate("windowEnd")),
                d.getDouble("observedValue"),
                d.getDouble("baselineMean"),
                d.getDouble("baselineStdDev"),
                d.getDouble("zScore"),
                d.getDouble("score"),
                d.getString("description"));
    }

    private static Date enDate(Instant i) {
        return i == null ? null : Date.from(i);
    }

    private static Instant enInstant(Date d) {
        return d == null ? null : d.toInstant();
    }
}