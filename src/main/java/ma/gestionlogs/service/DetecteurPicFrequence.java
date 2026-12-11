package ma.gestionlogs.service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import ma.gestionlogs.model.Anomaly;
import ma.gestionlogs.model.AnomalyType;

public class DetecteurPicFrequence {

    private final AnomalyDetectionConfig config;

    public DetecteurPicFrequence(AnomalyDetectionConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("DetecteurPicFrequence : la configuration est null");
        }
        config.verifierCoherence();
        this.config = config;
    }

    public Optional<Anomaly> detecter(String machine, List<Double> historique, double valeurCible,
                                      FenetreTemps fenetreCible, Instant detecteLe) {
        if (machine == null || historique == null || fenetreCible == null) {
            throw new IllegalArgumentException(
                    "detecter : machine, historique et fenetreCible sont obligatoires");
        }

        if (historique.size() < config.getMinFenetresReference()) {
            return Optional.empty();
        }
        if (valeurCible < config.getMinLogsFenetre()) {
            return Optional.empty();
        }

        double moyenne = StatisticsUtils.moyenne(historique);
        double ecartTypeEff = StatisticsUtils.ecartTypeEffectif(
                StatisticsUtils.ecartTypeEchantillon(historique), config.getEcartTypeMinVolume());
        double z = StatisticsUtils.scoreZ(valeurCible, moyenne, ecartTypeEff);

        return config.niveauPourZ(z).map(niveau -> new Anomaly(
                AnomalyType.FREQUENCY_SPIKE, niveau, machine, detecteLe,
                fenetreCible.getDebut(), fenetreCible.getFin(),
                valeurCible, moyenne, ecartTypeEff, z,
                StatisticsUtils.scoreAnomalie(z, config.getZMax()),
                decrire(valeurCible, moyenne, fenetreCible)));
    }

    private static String decrire(double valeurCible, double moyenne, FenetreTemps fenetre) {
        return formater(valeurCible) + " logs en " + fenetre.duree().getSeconds()
                + " s contre " + formater(moyenne) + " en moyenne";
    }


    private static String formater(double valeur) {
        return valeur == Math.rint(valeur)
                ? String.valueOf((long) valeur)
                : String.format(Locale.ROOT, "%.1f", valeur);
    }
}