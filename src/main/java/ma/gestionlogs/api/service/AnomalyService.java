package ma.gestionlogs.api.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import ma.gestionlogs.api.dto.AnomalyDto;
import ma.gestionlogs.api.dto.PageResult;
import ma.gestionlogs.model.Anomaly;
import ma.gestionlogs.model.AnomalyLevel;
import ma.gestionlogs.repository.AnomalyRepository;

public class AnomalyService {

    private final AnomalyRepository repository;

    public AnomalyService(AnomalyRepository repository) {
        this.repository = repository;
    }

    public AnomalyDto findById(String id) {
        Anomaly anomaly = repository.findById(id);
        if (anomaly == null) {
            return null;
        }
        return new AnomalyDto(anomaly);
    }

    public PageResult<AnomalyDto> search(AnomalyLevel level,
                                         String hostname,
                                         Instant from,
                                         Instant to,
                                         int page,
                                         int size,
                                         Integer limit) {

        List<Anomaly> all = repository.findAll();
        List<Anomaly> filtered = new ArrayList<>();

        for (Anomaly a : all) {
            if (level != null && a.getLevel() != level) {
                continue;
            }
            if (hostname != null && !hostname.equals(a.getHostname())) {
                continue;
            }
            if (from != null) {
                if (a.getDetectedAt() == null || a.getDetectedAt().isBefore(from)) {
                    continue;
                }
            }
            if (to != null) {
                if (a.getDetectedAt() == null || !a.getDetectedAt().isBefore(to)) {
                    continue;
                }
            }
            filtered.add(a);
        }

        long totalElements = filtered.size();
        int totalPages = size == 0 ? 0 : (int) Math.ceil((double) totalElements / size);

        int maxResults = size;
        if (limit != null && limit < maxResults) {
            maxResults = limit;
        }

        List<AnomalyDto> content = new ArrayList<>();
        int start = page * size;
        for (int i = start; i < filtered.size() && content.size() < maxResults; i++) {
            content.add(new AnomalyDto(filtered.get(i)));
        }

        return new PageResult<>(content, page, size, totalElements, totalPages);
    }
}