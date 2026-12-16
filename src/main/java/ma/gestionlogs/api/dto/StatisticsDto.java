package ma.gestionlogs.api.dto;

import java.util.Map;

public class StatisticsDto {

    private long totalLogs;
    private Map<String, Long> logsBySeverity;
    private long totalAnomalies;
    private Map<String, Long> anomaliesByLevel;
    private Map<String, Long> logsByHostname;

    public StatisticsDto(long totalLogs,
                         Map<String, Long> logsBySeverity,
                         long totalAnomalies,
                         Map<String, Long> anomaliesByLevel,
                         Map<String, Long> logsByHostname) {
        this.totalLogs = totalLogs;
        this.logsBySeverity = logsBySeverity;
        this.totalAnomalies = totalAnomalies;
        this.anomaliesByLevel = anomaliesByLevel;
        this.logsByHostname = logsByHostname;
    }

    public long getTotalLogs() { return totalLogs; }
    public Map<String, Long> getLogsBySeverity() { return logsBySeverity; }
    public long getTotalAnomalies() { return totalAnomalies; }
    public Map<String, Long> getAnomaliesByLevel() { return anomaliesByLevel; }
    public Map<String, Long> getLogsByHostname() { return logsByHostname; }
}