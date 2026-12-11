package ma.gestionlogs.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import ma.gestionlogs.functional.FiltresLogs;
import ma.gestionlogs.model.Anomaly;
import ma.gestionlogs.model.LogEvent;
import ma.gestionlogs.repository.AnomalyRepository;
import ma.gestionlogs.repository.LogRepository;

public class AnomalyDetectionService {

    private final LogRepository logRepository;
    private final AnomalyRepository anomalyRepository;
    private final AnomalyDetectionConfig config;
    private final DetecteurPicFrequence detecteurFrequence;
    private final DetecteurConcentrationSeverite detecteurSeverite;
    private final Consumer<Anomaly> affichage;

    public AnomalyDetectionService(LogRepository logRepository,
                                   AnomalyRepository anomalyRepository,
                                   AnomalyDetectionConfig config) {
        this(logRepository, anomalyRepository, config,
                anomalie -> System.out.println("[ANOMALIE] " + anomalie));
    }

    public AnomalyDetectionService(LogRepository logRepository,
                                   AnomalyRepository anomalyRepository,
                                   AnomalyDetectionConfig config,
                                   Consumer<Anomaly> affichage) {
        if (logRepository == null || anomalyRepository == null || config == null || affichage == null) {
            throw new IllegalArgumentException("AnomalyDetectionService : aucun parametre ne peut etre null");
        }
        this.logRepository = logRepository;
        this.anomalyRepository = anomalyRepository;
        this.config = config;
        this.detecteurFrequence = new DetecteurPicFrequence(config);        // verifie aussi la coherence
        this.detecteurSeverite = new DetecteurConcentrationSeverite(config);
        this.affichage = affichage;
    }

    public List<Anomaly> analyze(Instant now) {
        if (now == null) {
            throw new IllegalArgumentException("analyze : now est null");
        }

        FenetreTemps cible = FenetreTemps.cible(now, config.getDureeFenetre());
        List<FenetreTemps> reference =
                ComptageFenetres.fenetresReference(cible, config.getNbFenetresReference());

        List<LogEvent> logs = logRepository.findByPeriod(reference.get(0).getDebut(), cible.getFin());

        List<FenetreTemps> toutesLesFenetres = new ArrayList<>(reference);
        toutesLesFenetres.add(cible);
        int nbReference = reference.size();

        Map<String, List<Double>> seriesVolume = ComptageFenetres.serieVolume(logs, toutesLesFenetres);
        Predicate<LogEvent> estGrave = FiltresLogs.severiteElevee(config.getSeveritesElevees());
        Map<String, List<ComptesFenetre>> comptesSeverite =
                ProportionsSeverite.comptesParFenetre(logs, toutesLesFenetres, estGrave);

        List<Anomaly> anomalies = Stream.concat(
                        anomaliesFrequence(seriesVolume, nbReference, cible, now),
                        anomaliesSeverite(comptesSeverite, nbReference, cible, now))
                .collect(Collectors.toList());

        Consumer<Anomaly> enregistrerPuisAfficher = anomalyRepository::save;
        anomalies.forEach(enregistrerPuisAfficher.andThen(affichage));

        return anomalies;
    }

    private Stream<Anomaly> anomaliesFrequence(Map<String, List<Double>> series, int nbReference,
                                               FenetreTemps cible, Instant now) {
        return series.entrySet().stream()
                .map(entree -> analyserVolume(entree.getKey(), entree.getValue(), nbReference, cible, now))
                .flatMap(Optional::stream);
    }

    private Stream<Anomaly> anomaliesSeverite(Map<String, List<ComptesFenetre>> comptes, int nbReference,
                                              FenetreTemps cible, Instant now) {
        return comptes.entrySet().stream()
                .map(entree -> analyserSeverite(entree.getKey(), entree.getValue(), nbReference, cible, now))
                .flatMap(Optional::stream);
    }

    private Optional<Anomaly> analyserVolume(String machine, List<Double> serie, int nbReference,
                                             FenetreTemps cible, Instant now) {
        List<Double> historique = serie.subList(0, nbReference);
        double valeurCible = serie.get(nbReference);
        return detecteurFrequence.detecter(
                machine, historiqueDepuisPremierLog(historique), valeurCible, cible, now);
    }

    private Optional<Anomaly> analyserSeverite(String machine, List<ComptesFenetre> comptes, int nbReference,
                                               FenetreTemps cible, Instant now) {
        return detecteurSeverite.detecter(
                machine, comptes.subList(0, nbReference), comptes.get(nbReference), cible, now);
    }

    private static List<Double> historiqueDepuisPremierLog(List<Double> historique) {
        for (int i = 0; i < historique.size(); i++) {
            if (historique.get(i) > 0) {
                return historique.subList(i, historique.size());
            }
        }
        return List.of();
    }
}