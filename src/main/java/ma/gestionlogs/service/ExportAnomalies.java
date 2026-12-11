package ma.gestionlogs.service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import ma.gestionlogs.model.Anomaly;

public final class ExportAnomalies {

    private static final String SEPARATEUR = ";";

    private static final String ENTETE = String.join(SEPARATEUR,
            "id", "type", "level", "hostname", "detectedAt", "windowStart", "windowEnd",
            "observedValue", "baselineMean", "baselineStdDev", "zScore", "score", "description");

    private ExportAnomalies() {
 
    }

    public static void exporter(List<Anomaly> anomalies, Path fichier) throws IOException {
        if (anomalies == null || fichier == null) {
            throw new IllegalArgumentException("exporter : il faut une liste d'anomalies et un fichier");
        }
        if (fichier.getParent() != null) {
            Files.createDirectories(fichier.getParent());
        }
  
        try (BufferedWriter ecrivain = Files.newBufferedWriter(fichier, StandardCharsets.UTF_8)) {
            ecrivain.write(ENTETE);
            ecrivain.newLine();
            for (Anomaly anomalie : anomalies) {
                ecrivain.write(versLigne(anomalie));
                ecrivain.newLine();
            }
        }
    }

    static String versLigne(Anomaly a) {
        return Stream.of(
                        a.getId(),
                        a.getType(),
                        a.getLevel(),
                        a.getHostname(),
                        a.getDetectedAt(),
                        a.getWindowStart(),
                        a.getWindowEnd(),
                        nombre(a.getObservedValue()),
                        nombre(a.getBaselineMean()),
                        nombre(a.getBaselineStdDev()),
                        nombre(a.getZScore()),
                        nombre(a.getScore()),
                        a.getDescription())
                .map(ExportAnomalies::texte)
                .map(ExportAnomalies::echapper)
                .collect(Collectors.joining(SEPARATEUR));
    }

    private static String nombre(double valeur) {
        return String.format(Locale.ROOT, "%.3f", valeur);
    }

    private static String texte(Object valeur) {
        return valeur == null ? "" : valeur.toString();
    }

    static String echapper(String texte) {
        boolean aProteger = texte.contains(SEPARATEUR) || texte.contains("\"")
                || texte.contains("\n") || texte.contains("\r");
        return aProteger ? "\"" + texte.replace("\"", "\"\"") + "\"" : texte;
    }
}