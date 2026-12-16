package ma.gestionlogs;

import java.time.Instant;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

import org.bson.Document;

import ma.gestionlogs.model.Anomaly;
import ma.gestionlogs.model.AnomalyLevel;
import ma.gestionlogs.model.AnomalyType;
import ma.gestionlogs.repository.AnomalyRepository;
import ma.gestionlogs.repository.MongoAnomalyRepository;
import ma.gestionlogs.repository.MongoConnection;

/**
 * Test T7 du cahier des charges : MongoAnomalyRepository, sauvegarde puis relecture dans la base
 * de TEST gestion_logs_test (jamais dans gestion_logs). MongoDB doit etre demarre.
 */
public class MongoAnomalyRepositoryTest {

    private static final String URI_TEST = "mongodb://localhost:27017/?serverSelectionTimeoutMS=5000";
    private static final String BASE_TEST = "gestion_logs_test";

    private static int reussis = 0;
    private static int echoues = 0;

    public static void main(String[] args) {
        try (MongoConnection connexion = new MongoConnection(URI_TEST, BASE_TEST)) {
            if (!connexion.ping()) {
                System.err.println("MongoDB inaccessible : demarrez le service MongoDB avant ce test.");
                System.exit(1);
            }

            // On repart d'une collection vide : uniquement dans la base de TEST
            connexion.getAnomaliesCollection().drop();
            AnomalyRepository depot = new MongoAnomalyRepository(connexion.getAnomaliesCollection());

            testerSauvegardeEtRelecture(connexion, depot);
            testerRecherches(depot);
        }

        System.out.println();
        System.out.println("Resultat : " + reussis + " reussi(s), " + echoues + " echec(s)");
        if (echoues > 0) {
            System.exit(1);
        }
    }

    private static void testerSauvegardeEtRelecture(MongoConnection connexion, AnomalyRepository depot) {
        Anomaly a = creer(AnomalyType.FREQUENCY_SPIKE, AnomalyLevel.CRITICAL, "rhel-andreas",
                "2026-11-06T18:30:00Z", "2026-11-06T18:31:02Z");

        depot.save(a);
        depot.save(a);   // 2e fois : meme _id, donc remplacement et pas de doublon

        verifier("T7 : une seule anomalie en base apres deux sauvegardes (pas de doublon)",
                () -> connexion.getAnomaliesCollection().countDocuments() == 1);

        List<Anomaly> relues = depot.findAll();
        verifier("T7 : findAll renvoie l'anomalie sauvegardee", () -> relues.size() == 1);
        if (relues.size() != 1) {
            return;
        }
        Anomaly r = relues.get(0);

        // Une verification par champ, rangees dans une Map : nom du champ -> condition
        Map<String, BooleanSupplier> champs = new LinkedHashMap<>();
        champs.put("id", () -> a.getId().equals(r.getId()));
        champs.put("type", () -> a.getType() == r.getType());
        champs.put("level", () -> a.getLevel() == r.getLevel());
        champs.put("hostname", () -> a.getHostname().equals(r.getHostname()));
        champs.put("detectedAt", () -> a.getDetectedAt().equals(r.getDetectedAt()));
        champs.put("windowStart", () -> a.getWindowStart().equals(r.getWindowStart()));
        champs.put("windowEnd", () -> a.getWindowEnd().equals(r.getWindowEnd()));
        champs.put("observedValue", () -> a.getObservedValue() == r.getObservedValue());
        champs.put("baselineMean", () -> a.getBaselineMean() == r.getBaselineMean());
        champs.put("baselineStdDev", () -> a.getBaselineStdDev() == r.getBaselineStdDev());
        champs.put("zScore", () -> a.getZScore() == r.getZScore());
        champs.put("score", () -> a.getScore() == r.getScore());
        champs.put("description", () -> a.getDescription().equals(r.getDescription()));
        champs.forEach((nom, condition) -> verifier("T7 : champ " + nom + " restitue", condition));

        // Le document brut, tel que MongoDB le stocke
        Document brut = connexion.getAnomaliesCollection().find().first();
        verifier("T7 : le _id du document est l'identifiant deterministe",
                () -> a.getId().equals(brut.getString("_id")));
        verifier("T7 : detectedAt est stocke en date BSON (java.util.Date)",
                () -> brut.get("detectedAt") instanceof Date);
    }

    private static void testerRecherches(AnomalyRepository depot) {
        depot.save(creer(AnomalyType.FREQUENCY_SPIKE, AnomalyLevel.MEDIUM, "rhel-nassim",
                "2026-11-06T18:35:00Z", "2026-11-06T18:36:01Z"));
        depot.save(creer(AnomalyType.HIGH_SEVERITY_CONCENTRATION, AnomalyLevel.HIGH, "rhel-andreas",
                "2026-11-06T18:40:00Z", "2026-11-06T18:41:03Z"));

        verifier("Recherche : findAll = 3 anomalies", () -> depot.findAll().size() == 3);
        verifier("Recherche : la plus recente (detectedAt) en premier",
                () -> depot.findAll().get(0).getType() == AnomalyType.HIGH_SEVERITY_CONCENTRATION);
        verifier("Recherche : findByLevel(CRITICAL) = 1", () -> depot.findByLevel(AnomalyLevel.CRITICAL).size() == 1);
        verifier("Recherche : findByHostname(rhel-andreas) = 2", () -> depot.findByHostname("rhel-andreas").size() == 2);
        verifier("Recherche : findByPeriod 18:31:00 -> 18:41:00 = 2",
                () -> depot.findByPeriod(Instant.parse("2026-11-06T18:31:00Z"), Instant.parse("2026-11-06T18:41:00Z")).size() == 2);
        verifier("Recherche : findByPeriod 18:31:02 -> 18:36:01 = 1 (from inclus, to exclu)",
                () -> depot.findByPeriod(Instant.parse("2026-11-06T18:31:02Z"), Instant.parse("2026-11-06T18:36:01Z")).size() == 1);
    }

    private static Anomaly creer(AnomalyType type, AnomalyLevel niveau, String machine,
                                 String debutFenetre, String detection) {
        Instant debut = Instant.parse(debutFenetre);
        return new Anomaly(type, niveau, machine, Instant.parse(detection), debut, debut.plusSeconds(60),
                25.0, 10.0, 1.155, 12.99, 0.9, "25 logs en 60 s contre 10 en moyenne");
    }

    private static void verifier(String nom, BooleanSupplier condition) {
        try {
            if (condition.getAsBoolean()) {
                reussis++;
                System.out.println("[OK]    " + nom);
            } else {
                echoues++;
                System.out.println("[ECHEC] " + nom);
            }
        } catch (RuntimeException e) {
            echoues++;
            System.out.println("[ECHEC] " + nom + " -> exception inattendue : " + e);
        }
    }
}