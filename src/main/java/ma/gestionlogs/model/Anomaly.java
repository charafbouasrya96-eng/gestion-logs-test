package ma.gestionlogs.model;

import java.time.Instant;

/**
 * Une anomalie statistique detectee dans les logs (pic de frequence, concentration
 * de severite elevee...). Objet immuable : une fois detectee, une anomalie ne change plus.
 *
 * Les noms des champs et des getters sont en anglais car l'API REST et le frontend
 * (phases 3 et 4) les reutiliseront tels quels : ne pas les renommer.
 */
public class Anomaly {

    private final String id;
    private final AnomalyType type;
    private final AnomalyLevel level;
    private final String hostname;
    private final Instant detectedAt;
    private final Instant windowStart;
    private final Instant windowEnd;
    private final double observedValue;
    private final double baselineMean;
    private final double baselineStdDev;
    private final double zScore;
    private final double score;
    private final String description;

    /**
     * Cree une anomalie. L'identifiant est calcule automatiquement : type|hostname|debut de fenetre.
     *
     * @throws IllegalArgumentException si le type, le niveau, le hostname ou le debut de
     *         fenetre est absent, ou si le score n'est pas compris entre 0 et 1
     */
    public Anomaly(AnomalyType type, AnomalyLevel level, String hostname,
                   Instant detectedAt, Instant windowStart, Instant windowEnd,
                   double observedValue, double baselineMean, double baselineStdDev,
                   double zScore, double score, String description) {
        if (type == null || level == null || hostname == null || hostname.isBlank()
                || windowStart == null) {
            throw new IllegalArgumentException(
                    "Anomaly : type, level, hostname et windowStart sont obligatoires");
        }
        if (score < 0.0 || score > 1.0) {
            throw new IllegalArgumentException(
                    "Anomaly : le score doit etre entre 0 et 1 (recu : " + score + ")");
        }
        this.id = construireId(type, hostname, windowStart);
        this.type = type;
        this.level = level;
        this.hostname = hostname;
        this.detectedAt = detectedAt;
        this.windowStart = windowStart;
        this.windowEnd = windowEnd;
        this.observedValue = observedValue;
        this.baselineMean = baselineMean;
        this.baselineStdDev = baselineStdDev;
        this.zScore = zScore;
        this.score = score;
        this.description = description;
    }

    /**
     * Identifiant deterministe : type|hostname|debut de fenetre.
     * Re-analyser la meme fenetre donne le meme identifiant, donc pas de doublon.
     */
    public static String construireId(AnomalyType type, String hostname, Instant windowStart) {
        return type + "|" + hostname + "|" + windowStart;
    }

    public String getId() { return id; }
    public AnomalyType getType() { return type; }
    public AnomalyLevel getLevel() { return level; }
    public String getHostname() { return hostname; }
    public Instant getDetectedAt() { return detectedAt; }
    public Instant getWindowStart() { return windowStart; }
    public Instant getWindowEnd() { return windowEnd; }
    public double getObservedValue() { return observedValue; }
    public double getBaselineMean() { return baselineMean; }
    public double getBaselineStdDev() { return baselineStdDev; }
    public double getZScore() { return zScore; }
    public double getScore() { return score; }
    public String getDescription() { return description; }

    @Override
    public String toString() {
        return "Anomaly[" + type + ", " + level + ", " + hostname
                + ", fenetre=" + windowStart + ", z=" + zScore + ", score=" + score
                + "] " + description;
    }
}