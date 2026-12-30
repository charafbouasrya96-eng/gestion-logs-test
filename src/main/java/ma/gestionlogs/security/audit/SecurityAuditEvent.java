
package ma.gestionlogs.security.audit;

import java.time.Instant;

public class SecurityAuditEvent {

    private String username;
    private String action;
    private String status;
    private Instant timestamp;

    public SecurityAuditEvent(
            String username,
            String action,
            String status) {

        this.username = username;
        this.action = action;
        this.status = status;
        this.timestamp = Instant.now();
    }

    public String getUsername() {
        return username;
    }

    public String getAction() {
        return action;
    }

    public String getStatus() {
        return status;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
