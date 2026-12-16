package ma.gestionlogs.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import ma.gestionlogs.model.LogEvent;

/**
 * Compte les logs par machine et par fenetre de temps (exigences EF1 et EF2, section 5.1).
 * Classe utilitaire : que des methodes statiques, aucun etat.
 */
public final class ComptageFenetres {

    /** Nom de la "machine" qui regroupe les logs de toutes les machines. */
    public static final String TOUS = "ALL";

    /** Nom utilise quand un log n'a pas de hostname. */
    private static final String MACHINE_INCONNUE = "INCONNU";

    private ComptageFenetres() {
    }

    /**
     * Fabrique une fonction qui donne, pour un instant, le debut de la fenetre qui le contient.
     * Exemple (duree 60 s) : 18:31:42 -> 18:31:00.
     *
     */
    public static Function<Instant, Instant> debutDeFenetre(Duration duree) {
        if (duree == null || duree.toMillis() <= 0) {
            throw new IllegalArgumentException("debutDeFenetre : la duree doit etre >= 1 ms");
        }
        long dureeMs = duree.toMillis();
        return instant -> {
            long ms = instant.toEpochMilli();
            return Instant.ofEpochMilli(ms - Math.floorMod(ms, dureeMs));
        };
    }

    /**
     * Les nbFenetres fenetres qui precedent la fenetre cible (la cible est exclue),
     * de la plus ancienne a la plus recente.
     *
     */
    public static List<FenetreTemps> fenetresReference(FenetreTemps cible, int nbFenetres) {
        if (cible == null || nbFenetres <= 0) {
            throw new IllegalArgumentException(
                    "fenetresReference : il faut une cible et nbFenetres > 0");
        }
        return Stream.iterate(cible.precedente(), FenetreTemps::precedente)
                .limit(nbFenetres)
                .sorted(Comparator.comparing(FenetreTemps::getDebut))
                .collect(Collectors.toList());
    }

    public static Map<String, List<Double>> serieVolume(List<LogEvent> logs, List<FenetreTemps> fenetres) {
        if (logs == null || fenetres == null || fenetres.isEmpty()) {
            throw new IllegalArgumentException(
                    "serieVolume : il faut une liste de logs et au moins une fenetre");
        }
        Function<Instant, Instant> debutDeFenetre = debutDeFenetre(fenetres.get(0).duree());

        // On ignore les logs sans date de reception (ne devrait pas arriver)
        List<LogEvent> logsDates = logs.stream()
                .filter(log -> log.getReceivedTimestamp() != null)
                .collect(Collectors.toList());

        // machine -> (debut de fenetre -> nombre de logs)
        Map<String, Map<Instant, Long>> comptesParMachine = logsDates.stream()
                .collect(Collectors.groupingBy(
                        ComptageFenetres::nomMachine,
                        Collectors.groupingBy(
                                log -> debutDeFenetre.apply(log.getReceivedTimestamp()),
                                Collectors.counting())));

        // toutes machines confondues : (debut de fenetre -> nombre de logs)
        Map<Instant, Long> comptesGlobaux = logsDates.stream()
                .collect(Collectors.groupingBy(
                        log -> debutDeFenetre.apply(log.getReceivedTimestamp()),
                        Collectors.counting()));

        Map<String, List<Double>> resultat = new TreeMap<>();
        comptesParMachine.forEach((machine, comptes) -> resultat.put(machine, versSerie(comptes, fenetres)));
        resultat.put(TOUS, versSerie(comptesGlobaux, fenetres));
        return resultat;
    }

    /** Transforme "debut de fenetre -> nombre" en liste ordonnee, avec 0.0 pour les fenetres vides. */
    private static List<Double> versSerie(Map<Instant, Long> comptes, List<FenetreTemps> fenetres) {
        return fenetres.stream()
                .map(fenetre -> comptes.getOrDefault(fenetre.getDebut(), 0L).doubleValue())
                .collect(Collectors.toList());
    }

    static String nomMachine(LogEvent log) {
        return log.getHostname() == null ? MACHINE_INCONNUE : log.getHostname();
    }
}