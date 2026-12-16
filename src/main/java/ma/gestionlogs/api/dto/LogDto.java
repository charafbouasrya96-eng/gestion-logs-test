package ma.gestionlogs.api.dto;

import ma.gestionlogs.model.LogEvent;

public class LogDto {

    private String id;
    private String eventTimestamp;
    private String receivedTimestamp;
    private String hostname;
    private String service;
    private String severity;
    private String category;
    private String message;
    private String sourceAddress;
    private String username;

    public LogDto() {
    }

    public LogDto(LogEvent e) {
        this.id = e.getId();
        this.eventTimestamp = e.getEventTimestamp() == null ? null : e.getEventTimestamp().toString();
        this.receivedTimestamp = e.getReceivedTimestamp() == null ? null : e.getReceivedTimestamp().toString();
        this.hostname = e.getHostname();
        this.service = e.getService();
        this.severity = e.getSeverity();
        this.category = e.getCategory();
        this.message = e.getMessage();
        this.sourceAddress = e.getSourceAddress();
        this.username = e.getUsername();
    }

    public String getId() { return id; }
    public String getEventTimestamp() { return eventTimestamp; }
    public String getReceivedTimestamp() { return receivedTimestamp; }
    public String getHostname() { return hostname; }
    public String getService() { return service; }
    public String getSeverity() { return severity; }
    public String getCategory() { return category; }
    public String getMessage() { return message; }
    public String getSourceAddress() { return sourceAddress; }
    public String getUsername() { return username; }
}