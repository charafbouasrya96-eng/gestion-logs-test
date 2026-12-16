package ma.gestionlogs.api.dto;

public class HealthStatus {

    private String status;
    private String mongodb;
    private String timestamp;

    public HealthStatus(String status, String mongodb, String timestamp) {
        this.status = status;
        this.mongodb = mongodb;
        this.timestamp = timestamp;
    }

    public String getStatus() {
        return status;
    }

    public String getMongodb() {
        return mongodb;
    }

    public String getTimestamp() {
        return timestamp;
    }
}