package ma.gestionlogs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import ma.gestionlogs.model.Anomaly;
import ma.gestionlogs.repository.AnomalyRepository;
import ma.gestionlogs.repository.LogRepository;
import ma.gestionlogs.repository.MongoAnomalyRepository;
import ma.gestionlogs.repository.MongoConnection;
import ma.gestionlogs.repository.MongoLogRepository;
import ma.gestionlogs.service.AnomalyDetectionConfig;
import ma.gestionlogs.service.AnomalyDetectionService;
import ma.gestionlogs.service.AnomalyScheduler;
import ma.gestionlogs.service.ConfigurationFichier;
import ma.gestionlogs.service.ExportAnomalies;

public class AnomalyDetectionMain {

    private static final Path FICHIER_CONFIG = Path.of("config", "anomalies.properties");

    public static void main(String[] args) {
        AnomalyDetectionConfig config;
        try {
            config = chargerConfiguration();
        } catch (IllegalArgumentException e) {
            System.err.println("Configuration invalide : " + e.getMessage());
            return;
        }

        try (MongoConnection mongo = new MongoConnection()) {
            if (!mongo.ping()) {
                System.err.println("MongoDB inaccessible : verifiez que le service MongoDB est demarre. Arret.");
                return;
            }

            LogRepository logs = new MongoLogRepository(mongo.getLogsCollection());
            AnomalyRepository anomalies = new MongoAnomalyRepository(mongo.getAnomaliesCollection());
            AnomalyDetectionService service = new AnomalyDetectionService(logs, anomalies, config);

            if (Arrays.asList(args).contains("--continu")) {
                executerEnContinu(service, config);
            } else {
                executerUneFois(service, args);
            }
        }
    }

    private static void executerUneFois(AnomalyDetectionService service, String[] args) {
        Instant maintenant;
        try {
            maintenant = valeurOption(args, "--instant").map(Instant::parse).orElseGet(Instant::now);
        } catch (DateTimeParseException e) {
            System.err.println("Instant invalide (format attendu : 2026-11-06T18:31:02Z) : " + e.getMessage());
            return;
        }
        System.out.println("Analyse manuelle, comme si nous etions le " + maintenant);

        List<Anomaly> detectees;
        try {
            detectees = service.analyze(maintenant);
        } catch (RuntimeException e) {

            System.err.println("L'analyse a echoue : " + e);
            return;
        }
        System.out.println(detectees.size() + " anomalie(s) detectee(s)");

        Optional<String> cheminExport = valeurOption(args, "--export");
        if (cheminExport.isPresent()) {
            exporter(detectees, Path.of(cheminExport.get()));
        }
    }

    private static void executerEnContinu(AnomalyDetectionService service, AnomalyDetectionConfig config) {
        AnomalyScheduler planificateur = new AnomalyScheduler(service, config.getPeriodeAnalyse());
        planificateur.demarrer();
        System.out.println("Analyse en continu. Appuyez sur Entree pour arreter.");
        try {
            System.in.read();
        } catch (IOException e) {
            System.err.println("Lecture du clavier impossible : " + e.getMessage());
        } finally {
            planificateur.arreter();
        }
    }

    static AnomalyDetectionConfig chargerConfiguration() {
        if (!Files.exists(FICHIER_CONFIG)) {
            System.out.println("Pas de fichier " + FICHIER_CONFIG + " : parametres par defaut.");
            return new AnomalyDetectionConfig();
        }
        try {
            AnomalyDetectionConfig config = ConfigurationFichier.charger(FICHIER_CONFIG);
            System.out.println("Parametres lus dans " + FICHIER_CONFIG);
            return config;
        } catch (IOException e) {
            System.err.println("Fichier " + FICHIER_CONFIG + " illisible (" + e.getMessage() + ") : parametres par defaut.");
            return new AnomalyDetectionConfig();
        }
    }

    private static void exporter(List<Anomaly> anomalies, Path fichier) {
        try {
            ExportAnomalies.exporter(anomalies, fichier);
            System.out.println("Anomalies exportees dans " + fichier.toAbsolutePath());
        } catch (IOException e) {
            System.err.println("Export impossible : " + e.getMessage());
        }
    }

    private static Optional<String> valeurOption(String[] args, String nom) {
        String prefixe = nom + "=";
        return Arrays.stream(args)
                .filter(argument -> argument.startsWith(prefixe))
                .map(argument -> argument.substring(prefixe.length()))
                .findFirst();
    }
}