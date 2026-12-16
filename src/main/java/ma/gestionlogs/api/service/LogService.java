package ma.gestionlogs.api.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import ma.gestionlogs.api.dto.LogDto;
import ma.gestionlogs.api.dto.PageResult;
import ma.gestionlogs.model.LogEvent;
import ma.gestionlogs.repository.LogRepository;

public class LogService {

    private final LogRepository repository;

    public LogService(LogRepository repository) {
        this.repository = repository;
    }

    public LogDto findById(String id) {
        LogEvent event = repository.findById(id);
        if (event == null) {
            return null;
        }
        return new LogDto(event);
    }

    public PageResult<LogDto> search(String hostname,
                                     String severity,
                                     String service,
                                     Instant from,
                                     Instant to,
                                     int page,
                                     int size,
                                     Integer limit) {

        List<LogEvent> all = repository.findAll();
        List<LogEvent> filtered = new ArrayList<>();

        for (LogEvent e : all) {
            if (hostname != null && !hostname.equals(e.getHostname())) {
                continue;
            }
            if (severity != null && !severity.equalsIgnoreCase(e.getSeverity())) {
                continue;
            }
            if (service != null && !service.equalsIgnoreCase(e.getService())) {
                continue;
            }
            if (from != null) {
                if (e.getReceivedTimestamp() == null || e.getReceivedTimestamp().isBefore(from)) {
                    continue;
                }
            }
            if (to != null) {
                if (e.getReceivedTimestamp() == null || !e.getReceivedTimestamp().isBefore(to)) {
                    continue;
                }
            }
            filtered.add(e);
        }

        long totalElements = filtered.size();
        int totalPages = size == 0 ? 0 : (int) Math.ceil((double) totalElements / size);

        int maxResults = size;
        if (limit != null && limit < maxResults) {
            maxResults = limit;
        }

        List<LogDto> content = new ArrayList<>();
        int start = page * size;
        for (int i = start; i < filtered.size() && content.size() < maxResults; i++) {
            content.add(new LogDto(filtered.get(i)));
        }

        return new PageResult<>(content, page, size, totalElements, totalPages);
    }
}