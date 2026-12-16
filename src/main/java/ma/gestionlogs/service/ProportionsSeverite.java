package ma.gestionlogs.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collector;
import java.util.stream.Collectors;

import ma.gestionlogs.model.LogEvent;


public final class ProportionsSeverite {

    /** Fenetre sans aucun log. */
    private static final ComptesFenetre VIDE = new ComptesFenetre(0, 0);

    private ProportionsSeverite() {
        
    }

   
    public static Map<String, List<ComptesFenetre>> comptesParFenetre(
            List<LogEvent> logs, List<FenetreTemps> fenetres, Predicate<LogEvent> estGrave) {
        if (logs == null || fenetres == null || fenetres.isEmpty() || estGrave == null) {
            throw new IllegalArgumentException(
                    "comptesParFenetre : il faut des logs, au moins une fenetre et un filtre");
        }
        Function<Instant, Instant> debutDeFenetre = ComptageFenetres.debutDeFenetre(fenetres.get(0).duree());

        List<LogEvent> logsDates = logs.stream()
                .filter(log -> log.getReceivedTimestamp() != null)
                .collect(Collectors.toList());

    
        Collector<LogEvent, ?, ComptesFenetre> compter = Collectors.teeing(
                Collectors.counting(),
                Collectors.filtering(estGrave, Collectors.counting()),
                (total, graves) -> new ComptesFenetre(total, graves));

     
        Map<String, Map<Instant, ComptesFenetre>> parMachine = logsDates.stream()
                .collect(Collectors.groupingBy(
                        ComptageFenetres::nomMachine,
                        Collectors.groupingBy(
                                log -> debutDeFenetre.apply(log.getReceivedTimestamp()),
                                compter)));

    
        Map<Instant, ComptesFenetre> globaux = logsDates.stream()
                .collect(Collectors.groupingBy(
                        log -> debutDeFenetre.apply(log.getReceivedTimestamp()),
                        compter));

        Map<String, List<ComptesFenetre>> resultat = new TreeMap<>();
        parMachine.forEach((machine, comptes) -> resultat.put(machine, versListe(comptes, fenetres)));
        resultat.put(ComptageFenetres.TOUS, versListe(globaux, fenetres));
        return resultat;
    }

    
    public static List<Double> proportionsFenetresNonVides(List<ComptesFenetre> comptes) {
        if (comptes == null) {
            throw new IllegalArgumentException("proportionsFenetresNonVides : la liste est null");
        }
        return comptes.stream()
                .filter(c -> !c.estVide())
                .map(ComptesFenetre::proportionGraves)
                .collect(Collectors.toList());
    }

    private static List<ComptesFenetre> versListe(Map<Instant, ComptesFenetre> comptes,
                                                  List<FenetreTemps> fenetres) {
        return fenetres.stream()
                .map(fenetre -> comptes.getOrDefault(fenetre.getDebut(), VIDE))
                .collect(Collectors.toList());
    }
}