package ma.gestionlogs.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import ma.gestionlogs.model.Anomaly;
import ma.gestionlogs.model.AnomalyType;


public class DetecteurConcentrationSeverite {

    private final AnomalyDetectionConfig config;

    
    public DetecteurConcentrationSeverite(AnomalyDetectionConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("DetecteurConcentrationSeverite : la configuration est null");
        }
        config.verifierCoherence();
        this.config = config;
    }

    
    public Optional<Anomaly> detecter(String machine, List<ComptesFenetre> historique, ComptesFenetre cible,
                                      FenetreTemps fenetreCible, Instant detecteLe) {
        if (machine == null || historique == null || cible == null || fenetreCible == null) {
            throw new IllegalArgumentException(
                    "detecter : machine, historique, cible et fenetreCible sont obligatoires");
        }

       
        List<Double> proportions = ProportionsSeverite.proportionsFenetresNonVides(historique);
        if (proportions.size() < config.getMinFenetresReference()) {
            return Optional.empty();
        }
        
        if (cible.getNbLogs() < config.getMinLogsFenetre()) {
            return Optional.empty();
        }
       
        if (cible.getNbGraves() < config.getMinLogsGraves()) {
            return Optional.empty();
        }

    
        double proportionCible = cible.proportionGraves();   
        double moyenne = StatisticsUtils.moyenne(proportions);
        double ecartTypeEff = StatisticsUtils.ecartTypeEffectif(
                StatisticsUtils.ecartTypeEchantillon(proportions), config.getEcartTypeMinProportion());
        double z = StatisticsUtils.scoreZ(proportionCible, moyenne, ecartTypeEff);

       
        return config.niveauPourZ(z).map(niveau -> new Anomaly(
                AnomalyType.HIGH_SEVERITY_CONCENTRATION, niveau, machine, detecteLe,
                fenetreCible.getDebut(), fenetreCible.getFin(),
                proportionCible, moyenne, ecartTypeEff, z,
                StatisticsUtils.scoreAnomalie(z, config.getZMax()),
                decrire(cible, moyenne)));
    }

   
    private static String decrire(ComptesFenetre cible, double moyenne) {
        return cible.getNbGraves() + " logs graves sur " + cible.getNbLogs()
                + " (" + enPourcentage(cible.proportionGraves()) + " %) contre "
                + enPourcentage(moyenne) + " % en moyenne";
    }

    private static long enPourcentage(double proportion) {
        return Math.round(proportion * 100);
    }
}