package ma.gestionlogs.api.dto;

import ma.gestionlogs.model.Anomaly;

public class AnomalyDto {

    private String id;
    private String type;
    private String level;
    private String hostname;
    private String detectedAt;
    private String windowStart;
    private String windowEnd;
    private double observedValue;
    private double baselineMean;
    private double baselineStdDev;
    private double zScore;
    private double score;
    private String description;

    public AnomalyDto() {
    }

    public AnomalyDto(Anomaly a) {
        this.id = a.getId();
        this.type = a.getType() == null ? null : a.getType().name();
        this.level = a.getLevel() == null ? null : a.getLevel().name();
        this.hostname = a.getHostname();
        this.detectedAt = a.getDetectedAt() == null ? null : a.getDetectedAt().toString();
        this.windowStart = a.getWindowStart() == null ? null : a.getWindowStart().toString();
        this.windowEnd = a.getWindowEnd() == null ? null : a.getWindowEnd().toString();
        this.observedValue = a.getObservedValue();
        this.baselineMean = a.getBaselineMean();
        this.baselineStdDev = a.getBaselineStdDev();
        this.zScore = a.getZScore();
        this.score = a.getScore();
        this.description = a.getDescription();
    }

    public String getId() { return id; }
    public String getType() { return type; }
    public String getLevel() { return level; }
    public String getHostname() { return hostname; }
    public String getDetectedAt() { return detectedAt; }
    public String getWindowStart() { return windowStart; }
    public String getWindowEnd() { return windowEnd; }
    public double getObservedValue() { return observedValue; }
    public double getBaselineMean() { return baselineMean; }
    public double getBaselineStdDev() { return baselineStdDev; }
    public double getZScore() { return zScore; }
    public double getScore() { return score; }
    public String getDescription() { return description; }
}