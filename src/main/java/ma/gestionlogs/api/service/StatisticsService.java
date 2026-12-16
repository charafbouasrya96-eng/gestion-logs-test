package ma.gestionlogs.api.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ma.gestionlogs.api.dto.StatisticsDto;
import ma.gestionlogs.model.Anomaly;
import ma.gestionlogs.model.LogEvent;
import ma.gestionlogs.repository.AnomalyRepository;
import ma.gestionlogs.repository.LogRepository;

public class StatisticsService {

    private final LogRepository logRepository;
    private final AnomalyRepository anomalyRepository;

    public StatisticsService(LogRepository logRepository, AnomalyRepository anomalyRepository) {
        this.logRepository = logRepository;
        this.anomalyRepository = anomalyRepository;
    }

    public StatisticsDto compute() {
        List<LogEvent> logs = logRepository.findAll();
        List<Anomaly> anomalies = anomalyRepository.findAll();

        Map<String, Long> logsBySeverity = new HashMap<>();
        Map<String, Long> logsByHostname = new HashMap<>();
        Map<String, Long> anomaliesByLevel = new HashMap<>();

        for (LogEvent e : logs) {
            String sev = e.getSeverity() == null ? "UNKNOWN" : e.getSeverity();
            Long countSev = logsBySeverity.get(sev);
            if (countSev == null) {
                logsBySeverity.put(sev, 1L);
            } else {
                logsBySeverity.put(sev, countSev + 1);
            }

            String host = e.getHostname() == null ? "UNKNOWN" : e.getHostname();
            Long countHost = logsByHostname.get(host);
            if (countHost == null) {
                logsByHostname.put(host, 1L);
            } else {
                logsByHostname.put(host, countHost + 1);
            }
        }

        for (Anomaly a : anomalies) {
            String lvl = a.getLevel() == null ? "UNKNOWN" : a.getLevel().name();
            Long countLvl = anomaliesByLevel.get(lvl);
            if (countLvl == null) {
                anomaliesByLevel.put(lvl, 1L);
            } else {
                anomaliesByLevel.put(lvl, countLvl + 1);
            }
        }

        return new StatisticsDto(
                logs.size(),
                logsBySeverity,
                anomalies.size(),
                anomaliesByLevel,
                logsByHostname);
    }
}