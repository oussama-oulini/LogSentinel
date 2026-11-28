package ma.emsi.logsentinel.model;

import java.time.Instant;
import java.util.Objects;

public class EventLog {
    private Long id;
    private SecurityEvent event;
    private SecurityLog log;
    private String details;
    private Instant recordedAt;

    public EventLog() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public SecurityEvent getEvent() {
        return event;
    }

    public void setEvent(SecurityEvent event) {
        this.event = event;
    }

    public SecurityLog getLog() {
        return log;
    }

    public void setLog(SecurityLog log) {
        this.log = log;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Instant recordedAt) {
        this.recordedAt = recordedAt;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof EventLog eventLog
                && Objects.equals(id, eventLog.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
