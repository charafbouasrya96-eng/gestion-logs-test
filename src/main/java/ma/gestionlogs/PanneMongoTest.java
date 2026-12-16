package ma.gestionlogs;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import com.mongodb.MongoTimeoutException;

import ma.gestionlogs.model.Anomaly;
import ma.gestionlogs.model.AnomalyLevel;
import ma.gestionlogs.model.AnomalyType;
import ma.gestionlogs.model.LogEvent;
import ma.gestionlogs.repository.AnomalyRepository;
import ma.gestionlogs.repository.InMemoryAnomalyRepository;
import ma.gestionlogs.repository.InMemoryLogRepository;
import ma.gestionlogs.repository.LogRepository;
import ma.gestionlogs.repository.MongoAnomalyRepository;
import ma.gestionlogs.repository.MongoConnection;
import ma.gestionlogs.service.AnomalyDetectionConfig;
import ma.gestionlogs.service.AnomalyDetectionService;
import ma.gestionlogs.service.AnomalyScheduler;

public class PanneMongoTest {

    private static final String URI_INJOIGNABLE = "mongodb://localhost:27999/?serverSelectionTimeoutMS=500";

    private static int reussis = 0;
    private static int echoues = 0;

    public static void main(String[] args) {
        testerSauvegardeSansMongo();
        testerPlanificateurSurvitAUnePanne();

        System.out.println();
        System.out.println("Resultat : " + reussis + " reussi(s), " + echoues + " echec(s)");
        if (echoues > 0) {
            System.exit(1);
        }
    }

    private static void testerSauvegardeSansMongo() {
        Anomaly anomalie = new Anomaly(AnomalyType.FREQUENCY_SPIKE, AnomalyLevel.CRITICAL, "rhel-andreas",
                Instant.parse("2026-11-06T18:31:02Z"),
                Instant.parse("2026-11-06T18:30:00Z"), Instant.parse("2026-11-06T18:31:00Z"),
                25.0, 10.0, 1.155, 12.99, 1.0, "25 logs en 60 s contre 10 en moyenne");

        try (MongoConnection connexion = new MongoConnection(URI_INJOIGNABLE, "gestion_logs_test")) {
            AnomalyRepository depot = new MongoAnomalyRepository(connexion.getAnomaliesCollection());

            String erreurs = capturerErreurs(() ->
                    verifier("T8 : save sur un MongoDB injoignable ne lance aucune exception", () -> {
                        depot.save(anomalie);
                        return true;
                    }));

            verifier("T8 : un message d'erreur [MONGODB] est affiche",
                    () -> erreurs.contains("[MONGODB]"));
        }
    }

    private static void testerPlanificateurSurvitAUnePanne() {
        AtomicInteger appels = new AtomicInteger();
        LogRepository logsEnPanne = new InMemoryLogRepository() {
            @Override
            public List<LogEvent> findByPeriod(Instant from, Instant to) {
                if (appels.incrementAndGet() <= 3) {
                    throw new MongoTimeoutException("Timed out while waiting for a server (simulation de panne)");
                }
                return super.findByPeriod(from, to);
            }
        };

        AnomalyDetectionService service = new AnomalyDetectionService(
                logsEnPanne, new InMemoryAnomalyRepository(), new AnomalyDetectionConfig(), anomalie -> { });
        AnomalyScheduler planificateur = new AnomalyScheduler(service, Duration.ofMillis(100));

        String erreurs = capturerErreurs(() -> {
            planificateur.demarrer();
            attendreJusqua(() -> planificateur.getNbAnalysesReussies() >= 2, 5000);
            planificateur.arreter();
        });

        verifier("T8 : les 3 premieres analyses echouent (MongoDB en panne)",
                () -> planificateur.getNbAnalysesEchouees() == 3);
        verifier("T8 : le planificateur continue : des analyses reussissent apres la panne",
                () -> planificateur.getNbAnalysesReussies() >= 2);
        verifier("T8 : un message d'erreur par panne (3 au total)",
                () -> erreurs.lines().filter(ligne -> ligne.contains("[PLANIFICATEUR] Echec de l'analyse")).count() == 3);
        verifier("T8 : le planificateur s'arrete proprement",
                () -> !planificateur.estEnCours());
    }

    private static String capturerErreurs(Runnable action) {
        PrintStream erreurNormale = System.err;
        ByteArrayOutputStream tampon = new ByteArrayOutputStream();
        System.setErr(new PrintStream(tampon, true, StandardCharsets.UTF_8));
        try {
            action.run();
        } finally {
            System.setErr(erreurNormale);   
        }
        return tampon.toString(StandardCharsets.UTF_8);
    }

    private static boolean attendreJusqua(BooleanSupplier condition, long delaiMaxMs) {
        long limite = System.currentTimeMillis() + delaiMaxMs;
        while (System.currentTimeMillis() < limite) {
            if (condition.getAsBoolean()) {
                return true;
            }
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return condition.getAsBoolean();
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