package ma.gestionlogs.functional;

import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import ma.gestionlogs.model.LogEvent;

public final class FiltresLogs {

    private FiltresLogs() {
    	
    }

    
    public static Predicate<LogEvent> severiteElevee(Set<String> severitesElevees) {
        if (severitesElevees == null || severitesElevees.isEmpty()) {
            throw new IllegalArgumentException("severiteElevee : la liste de severites est absente ou vide");
        }
        Set<String> normalisees = severitesElevees.stream()
                .map(severite -> severite.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());

        return log -> log != null
                && log.getSeverity() != null
                && normalisees.contains(log.getSeverity().trim().toUpperCase(Locale.ROOT));
    }
}