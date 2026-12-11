package ma.gestionlogs.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;
import java.util.function.Consumer;

public final class ConfigurationFichier {

    private ConfigurationFichier() {
 
    }

    public static AnomalyDetectionConfig charger(Path fichier) throws IOException {
        Properties proprietes = new Properties();
        try (BufferedReader lecteur = Files.newBufferedReader(fichier, StandardCharsets.UTF_8)) {
            proprietes.load(lecteur);
        }

        AnomalyDetectionConfig config = new AnomalyDetectionConfig();
        Map<String, Consumer<String>> regles = reglesDeLecture(config);

        proprietes.stringPropertyNames().stream()
                .filter(cle -> !regles.containsKey(cle))
                .findFirst()
                .ifPresent(cle -> {
                    throw new IllegalArgumentException("Cle inconnue dans " + fichier + " : " + cle);
                });

        regles.forEach((cle, appliquer) -> {
            String valeur = proprietes.getProperty(cle);
            if (valeur != null) {
                try {
                    appliquer.accept(valeur.trim());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(
                            "Valeur invalide pour " + cle + " : '" + valeur.trim() + "'", e);
                }
            }
        });

        config.verifierCoherence();
        return config;
    }

    public static void sauvegarder(AnomalyDetectionConfig config, Path fichier) throws IOException {
        if (fichier.getParent() != null) {
            Files.createDirectories(fichier.getParent());
        }
        List<String> lignes = List.of(
                "# Parametres de la detection statistique d'anomalies (cahier des charges, sections 5 et 7)",
                "# Une ligne cle=valeur par parametre. Un parametre absent garde sa valeur par defaut.",
                "dureeFenetreSecondes=" + config.getDureeFenetre().getSeconds(),
                "periodeAnalyseSecondes=" + config.getPeriodeAnalyse().getSeconds(),
                "nbFenetresReference=" + config.getNbFenetresReference(),
                "minFenetresReference=" + config.getMinFenetresReference(),
                "minLogsFenetre=" + config.getMinLogsFenetre(),
                "minLogsGraves=" + config.getMinLogsGraves(),
                "seuilZ=" + config.getSeuilZ(),
                "seuilZHigh=" + config.getSeuilZHigh(),
                "seuilZCritical=" + config.getSeuilZCritical(),
                "zMax=" + config.getZMax(),
                "ecartTypeMinVolume=" + config.getEcartTypeMinVolume(),
                "ecartTypeMinProportion=" + config.getEcartTypeMinProportion(),
                "severitesElevees=" + String.join(",", new TreeSet<>(config.getSeveritesElevees())));
        Files.write(fichier, lignes, StandardCharsets.UTF_8);
    }

    private static Map<String, Consumer<String>> reglesDeLecture(AnomalyDetectionConfig config) {
        Map<String, Consumer<String>> regles = new LinkedHashMap<>();
        regles.put("dureeFenetreSecondes", v -> config.setDureeFenetre(Duration.ofSeconds(Long.parseLong(v))));
        regles.put("periodeAnalyseSecondes", v -> config.setPeriodeAnalyse(Duration.ofSeconds(Long.parseLong(v))));
        regles.put("nbFenetresReference", v -> config.setNbFenetresReference(Integer.parseInt(v)));
        regles.put("minFenetresReference", v -> config.setMinFenetresReference(Integer.parseInt(v)));
        regles.put("minLogsFenetre", v -> config.setMinLogsFenetre(Integer.parseInt(v)));
        regles.put("minLogsGraves", v -> config.setMinLogsGraves(Integer.parseInt(v)));
        regles.put("seuilZ", v -> config.setSeuilZ(Double.parseDouble(v)));
        regles.put("seuilZHigh", v -> config.setSeuilZHigh(Double.parseDouble(v)));
        regles.put("seuilZCritical", v -> config.setSeuilZCritical(Double.parseDouble(v)));
        regles.put("zMax", v -> config.setZMax(Double.parseDouble(v)));
        regles.put("ecartTypeMinVolume", v -> config.setEcartTypeMinVolume(Double.parseDouble(v)));
        regles.put("ecartTypeMinProportion", v -> config.setEcartTypeMinProportion(Double.parseDouble(v)));
        regles.put("severitesElevees", v -> config.setSeveritesElevees(Arrays.asList(v.split(","))));
        return regles;
    }
}