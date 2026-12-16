package ma.gestionlogs;

import java.io.OutputStream;
import java.io.PrintStream;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BooleanSupplier;

import ma.gestionlogs.model.Anomaly;
import ma.gestionlogs.model.AnomalyLevel;
import ma.gestionlogs.model.AnomalyType;
import ma.gestionlogs.model.LogEvent;
import ma.gestionlogs.repository.AnomalyRepository;
import ma.gestionlogs.repository.InMemoryAnomalyRepository;
import ma.gestionlogs.repository.InMemoryLogRepository;
import ma.gestionlogs.repository.LogRepository;
import ma.gestionlogs.service.AnomalyDetectionConfig;
import ma.gestionlogs.service.AnomalyDetectionService;
import ma.gestionlogs.service.ComptageFenetres;
import ma.gestionlogs.service.FenetreTemps;
import java.util.stream.Collectors;
import java.util.stream.IntStream;


public class AnomalyDetectionServiceTest {

    private static final String MACHINE = "rhel-andreas";
    private static final Instant DEBUT_CIBLE = Instant.parse("2026-11-06T18:30:00Z");
    private static final Instant MAINTENANT = Instant.parse("2026-11-06T18:31:02Z");
    private static final double TOLERANCE = 0.01;

    private static final int[] HISTORIQUE_A = {8, 10, 9, 11, 10, 12, 9, 10, 11, 10};
    private static final int[] HISTORIQUE_PLAT = {10, 10, 10, 10, 10, 10, 10, 10, 10, 10};

    private static int reussis = 0;
    private static int echoues = 0;

    public static void main(String[] args) {
        testerCasA();
        testerCasB();
        testerCasC();
        testerCasD();
        testerCasE();
        testerCasF();
        testerT3();
        testerT5();
        testerT6();
        testerT4();
        testerT4Limites();
        testerIndependanceM1M2();

        System.out.println();
        System.out.println("Resultat : " + reussis + " reussi(s), " + echoues + " echec(s)");
        if (echoues > 0) {
            System.exit(1);
        }
    }

    // ---------- Les tests ----------

    private static void testerCasA() {
        Optional<Anomaly> resultat = detecterPourMachine(HISTORIQUE_A, 25);
        verifier("Cas A : anomalie detectee", () -> resultat.isPresent());
        verifier("Cas A : type FREQUENCY_SPIKE",
                () -> resultat.filter(a -> a.getType() == AnomalyType.FREQUENCY_SPIKE).isPresent());
        verifier("Cas A : niveau CRITICAL",
                () -> resultat.filter(a -> a.getLevel() == AnomalyLevel.CRITICAL).isPresent());
        verifier("Cas A : score = 1",
                () -> resultat.filter(a -> egalApprox(a.getScore(), 1.0)).isPresent());
    }

    private static void testerCasB() {
        Optional<Anomaly> resultat = detecterPourMachine(HISTORIQUE_A, 14);
        verifier("Cas B : anomalie detectee", () -> resultat.isPresent());
        verifier("Cas B : niveau MEDIUM",
                () -> resultat.filter(a -> a.getLevel() == AnomalyLevel.MEDIUM).isPresent());
        verifier("Cas B : score = 0,577",
                () -> resultat.filter(a -> egalApprox(a.getScore(), 0.577)).isPresent());
    }

    private static void testerCasC() {
        verifier("Cas C (12 logs) : aucune anomalie (z < 3)",
                () -> detecterPourMachine(HISTORIQUE_A, 12).isEmpty());
    }

    private static void testerCasD() {
        verifier("Cas D (historique plat, 11 logs) : aucune anomalie grace a s_min",
                () -> detecterPourMachine(HISTORIQUE_PLAT, 11).isEmpty());
    }

    private static void testerCasE() {
        Optional<Anomaly> resultat = detecterPourMachine(HISTORIQUE_PLAT, 40);
        verifier("Cas E (historique plat, 40 logs) : CRITICAL",
                () -> resultat.filter(a -> a.getLevel() == AnomalyLevel.CRITICAL).isPresent());
        verifier("Cas E : score = 1",
                () -> resultat.filter(a -> egalApprox(a.getScore(), 1.0)).isPresent());
    }

    private static void testerCasF() {
        int[] historiqueCourt = {10, 10, 10, 10, 10};   
        verifier("Cas F (5 fenetres d'historique, 100 logs) : aucune anomalie (demarrage a froid)",
                () -> detecterPourMachine(historiqueCourt, 100).isEmpty());
    }

    private static void testerT3() {
        int[] historique = {3, 0, 2, 4, 1};   
        LogRepository logs = creerLogs(historique, 6);
        FenetreTemps cible = FenetreTemps.cible(MAINTENANT, Duration.ofSeconds(60));
        List<FenetreTemps> fenetres = new ArrayList<>(ComptageFenetres.fenetresReference(cible, 5));
        fenetres.add(cible);

        List<Double> serie = ComptageFenetres.serieVolume(logs.findAll(), fenetres).get(MACHINE);
        verifier("T3 : les fenetres vides comptent pour 0 dans la serie M1",
                () -> serie.equals(List.of(3.0, 0.0, 2.0, 4.0, 1.0, 6.0)));
    }

    private static void testerT5() {
        int[] historique = {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1};   
        verifier("T5 : 4 logs dans la cible (< min_count de 5) : aucune anomalie",
                () -> detecterPourMachine(historique, 4).isEmpty());
        verifier("T5 : 5 logs dans la cible (= min_count) : anomalie possible",
                () -> detecterPourMachine(historique, 5).isPresent());
    }

    private static void testerT6() {
        LogRepository logs = creerLogs(HISTORIQUE_A, 25);
        AnomalyRepository anomalies = new InMemoryAnomalyRepository();
        AnomalyDetectionService service = new AnomalyDetectionService(
                logs, anomalies, new AnomalyDetectionConfig(), anomalie -> { });

        service.analyze(MAINTENANT);
        int apresPremiereAnalyse = anomalies.findAll().size();
        service.analyze(MAINTENANT);   
        int apresDeuxiemeAnalyse = anomalies.findAll().size();

        verifier("T6 : une premiere analyse enregistre des anomalies",
                () -> apresPremiereAnalyse > 0);
        verifier("T6 : analyser deux fois la meme fenetre ne cree pas de doublon",
                () -> apresDeuxiemeAnalyse == apresPremiereAnalyse);
    }
    

    private static void testerT4() {
  
        LogRepository logs = creerLogsSeverite(repeter(12, 33), repeter(12, 1), 20, 12);
        List<Anomaly> anomalies = anomaliesDeLaMachine(logs);
        Optional<Anomaly> concentration = anomalieDeType(anomalies, AnomalyType.HIGH_SEVERITY_CONCENTRATION);

        verifier("T4 : HIGH_SEVERITY_CONCENTRATION produite (3 % puis 60 %, avec au moins 3 erreurs)",
                () -> concentration.isPresent());
        verifier("T4 : niveau CRITICAL",
                () -> concentration.filter(a -> a.getLevel() == AnomalyLevel.CRITICAL).isPresent());
        verifier("T4 : la valeur observee est la proportion de logs graves (0,6)",
                () -> concentration.filter(a -> egalApprox(a.getObservedValue(), 0.6)).isPresent());
        verifier("T4 : pas de pic de frequence (le volume baisse : 20 logs au lieu de 33)",
                () -> anomalieDeType(anomalies, AnomalyType.FREQUENCY_SPIKE).isEmpty());
    }

    private static void testerT4Limites() {
        int[] totauxNormaux = repeter(12, 33);
        int[] gravesNormaux = repeter(12, 1);

        verifier("T4 min_high : 2 logs graves sur 5 (40 %) : aucune concentration",
                () -> anomalieDeType(anomaliesDeLaMachine(
                        creerLogsSeverite(totauxNormaux, gravesNormaux, 5, 2)),
                        AnomalyType.HIGH_SEVERITY_CONCENTRATION).isEmpty());
        verifier("T4 min_count : 3 logs graves sur 4 (75 %) : aucune concentration",
                () -> anomalieDeType(anomaliesDeLaMachine(
                        creerLogsSeverite(totauxNormaux, gravesNormaux, 4, 3)),
                        AnomalyType.HIGH_SEVERITY_CONCENTRATION).isEmpty());
        verifier("T4 : 1 log grave sur 33 comme d'habitude : aucune concentration",
                () -> anomalieDeType(anomaliesDeLaMachine(
                        creerLogsSeverite(totauxNormaux, gravesNormaux, 33, 1)),
                        AnomalyType.HIGH_SEVERITY_CONCENTRATION).isEmpty());
        verifier("T4 demarrage a froid : 5 fenetres d'historique seulement : aucune concentration",
                () -> anomalieDeType(anomaliesDeLaMachine(
                        creerLogsSeverite(repeter(5, 33), repeter(5, 1), 20, 12)),
                        AnomalyType.HIGH_SEVERITY_CONCENTRATION).isEmpty());

        int[] totauxAvecVides = IntStream.concat(IntStream.of(repeter(9, 33)), IntStream.of(repeter(6, 0))).toArray();
        int[] gravesAvecVides = IntStream.concat(IntStream.of(repeter(9, 1)), IntStream.of(repeter(6, 0))).toArray();
        verifier("T4 : les fenetres vides ne comptent pas dans l'historique de severite",
                () -> anomalieDeType(anomaliesDeLaMachine(
                        creerLogsSeverite(totauxAvecVides, gravesAvecVides, 20, 12)),
                        AnomalyType.HIGH_SEVERITY_CONCENTRATION).isEmpty());
    }

    private static void testerIndependanceM1M2() {
  
        List<Anomaly> picSeul = anomaliesDeLaMachine(creerLogs(HISTORIQUE_A, 25));
        verifier("Pic de volume seul : FREQUENCY_SPIKE produite",
                () -> anomalieDeType(picSeul, AnomalyType.FREQUENCY_SPIKE).isPresent());
        verifier("Pic de volume seul : pas de concentration de severite",
                () -> anomalieDeType(picSeul, AnomalyType.HIGH_SEVERITY_CONCENTRATION).isEmpty());

        List<Anomaly> lesDeux = anomaliesDeLaMachine(
                creerLogsSeverite(repeter(12, 33), repeter(12, 1), 100, 60));
        verifier("Pic de volume et de gravite : FREQUENCY_SPIKE produite",
                () -> anomalieDeType(lesDeux, AnomalyType.FREQUENCY_SPIKE).isPresent());
        verifier("Pic de volume et de gravite : HIGH_SEVERITY_CONCENTRATION produite",
                () -> anomalieDeType(lesDeux, AnomalyType.HIGH_SEVERITY_CONCENTRATION).isPresent());
    }

    // ---------- Les outils de test ----------

    private static LogRepository creerLogs(int[] historique, int valeurCible) {
        LogRepository logs = new InMemoryLogRepository();
        sansAffichage(() -> {
            for (int i = 0; i < historique.length; i++) {
                Instant debutFenetre = DEBUT_CIBLE.minus(Duration.ofMinutes(historique.length - i));
                ajouterLogs(logs, debutFenetre, historique[i]);
            }
            ajouterLogs(logs, DEBUT_CIBLE, valeurCible);
        });
        return logs;
    }

    private static void ajouterLogs(LogRepository logs, Instant debutFenetre, int nombre) {
        for (int i = 0; i < nombre; i++) {
            LogEvent log = new LogEvent(MACHINE, "sshd", "INFO", "message de test");
            log.setReceivedTimestamp(debutFenetre.plusSeconds(10));
            logs.save(log);
        }
    }

    private static LogRepository creerLogsSeverite(int[] totaux, int[] graves, int totalCible, int gravesCible) {
        LogRepository logs = new InMemoryLogRepository();
        sansAffichage(() -> {
            for (int i = 0; i < totaux.length; i++) {
                Instant debutFenetre = DEBUT_CIBLE.minus(Duration.ofMinutes(totaux.length - i));
                ajouterLogsAvecGraves(logs, debutFenetre, totaux[i], graves[i]);
            }
            ajouterLogsAvecGraves(logs, DEBUT_CIBLE, totalCible, gravesCible);
        });
        return logs;
    }

    private static void ajouterLogsAvecGraves(LogRepository logs, Instant debutFenetre, int nombre, int graves) {
        for (int i = 0; i < nombre; i++) {
            String severite = i < graves ? "ERROR" : "INFO";
            LogEvent log = new LogEvent(MACHINE, "sshd", severite, "message de test");
            log.setReceivedTimestamp(debutFenetre.plusSeconds(10));
            logs.save(log);
        }
    }

    private static int[] repeter(int fois, int valeur) {
        return IntStream.generate(() -> valeur).limit(fois).toArray();
    }

    private static List<Anomaly> anomaliesDeLaMachine(LogRepository logs) {
        AnomalyDetectionService service = new AnomalyDetectionService(
                logs, new InMemoryAnomalyRepository(), new AnomalyDetectionConfig(), anomalie -> { });
        return service.analyze(MAINTENANT).stream()
                .filter(anomalie -> MACHINE.equals(anomalie.getHostname()))
                .collect(Collectors.toList());
    }

    private static Optional<Anomaly> anomalieDeType(List<Anomaly> anomalies, AnomalyType type) {
        return anomalies.stream()
                .filter(anomalie -> anomalie.getType() == type)
                .findFirst();
    }

    private static Optional<Anomaly> detecterPourMachine(int[] historique, int valeurCible) {
        LogRepository logs = creerLogs(historique, valeurCible);
        AnomalyDetectionService service = new AnomalyDetectionService(
                logs, new InMemoryAnomalyRepository(), new AnomalyDetectionConfig(), anomalie -> { });
        return service.analyze(MAINTENANT).stream()
                .filter(anomalie -> MACHINE.equals(anomalie.getHostname()))
                .findFirst();
    }

    private static void sansAffichage(Runnable action) {
        PrintStream sortieNormale = System.out;
        System.setOut(new PrintStream(OutputStream.nullOutputStream()));
        try {
            action.run();
        } finally {
            System.setOut(sortieNormale);   
        }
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

    private static boolean egalApprox(double reel, double attendu) {
        return Math.abs(reel - attendu) <= TOLERANCE;
    }
}