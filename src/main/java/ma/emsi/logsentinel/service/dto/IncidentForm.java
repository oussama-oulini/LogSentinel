package ma.emsi.logsentinel.service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.emsi.logsentinel.model.Severity;

/**
 * The editable part of an incident: what an administrator types to report one manually, or what the
 * assigned analyst corrects later. Status, dates and rule are managed by the service.
 */
public class IncidentForm {
    @NotBlank
    @Size(max = 255)
    private String title;

    @Size(max = 10_000)
    private String description;

    @NotNull private Severity severity;

    /** Optional; checked as an IPv4 or IPv6 address when present. */
    @Size(max = 45)
    private String sourceIp;

    /** Only used on manual creation; null assigns the least loaded active analyst. */
    private Long analystId;

    public IncidentForm() {}

    public IncidentForm(String title, String description, Severity severity, String sourceIp) {
        this.title = title;
        this.description = description;
        this.severity = severity;
        setSourceIp(sourceIp);
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Severity getSeverity() {
        return severity;
    }

    public void setSeverity(Severity severity) {
        this.severity = severity;
    }

    public String getSourceIp() {
        return sourceIp;
    }

    public void setSourceIp(String sourceIp) {
        this.sourceIp = sourceIp == null || sourceIp.isBlank() ? null : sourceIp.strip();
    }

    public Long getAnalystId() {
        return analystId;
    }

    public void setAnalystId(Long analystId) {
        this.analystId = analystId;
    }
}
