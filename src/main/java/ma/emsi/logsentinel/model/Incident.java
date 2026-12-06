package ma.emsi.logsentinel.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "incident")
public class Incident {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    @NotBlank
    @Size(max = 255)
    private String title;

    @Column(columnDefinition = "text")
    @Size(max = 10_000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    @NotNull
    private Severity severity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    @NotNull
    private IncidentStatus status;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "assigned_analyst_id")
    private AppUser assignedAnalyst;

    @Column(name = "source_ip", length = 45)
    @Size(max = 45)
    private String sourceIp;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "rule_id")
    private DetectionRule rule;

    @Column(name = "created_at", nullable = false)
    @NotNull
    private Instant createdAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @OneToMany(mappedBy = "incident", fetch = FetchType.LAZY)
    private List<SecurityEvent> events = new ArrayList<>();

    public Incident() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public IncidentStatus getStatus() {
        return status;
    }

    public void setStatus(IncidentStatus status) {
        this.status = status;
    }

    public AppUser getAssignedAnalyst() {
        return assignedAnalyst;
    }

    public void setAssignedAnalyst(AppUser assignedAnalyst) {
        this.assignedAnalyst = assignedAnalyst;
    }

    public String getSourceIp() {
        return sourceIp;
    }

    public void setSourceIp(String sourceIp) {
        this.sourceIp = sourceIp;
    }

    public DetectionRule getRule() {
        return rule;
    }

    public void setRule(DetectionRule rule) {
        this.rule = rule;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(Instant resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public List<SecurityEvent> getEvents() {
        return events;
    }

    public void setEvents(List<SecurityEvent> events) {
        this.events = events;
    }

    /** A resolution date is set exactly when the incident is resolved. */
    @AssertTrue(message = "resolvedAt must be set if and only if the incident is RESOLVED")
    public boolean isResolutionDateConsistent() {
        return status == null || (status == IncidentStatus.RESOLVED) == (resolvedAt != null);
    }

    /** UNDER_REVIEW is reserved for CRITICAL incidents. */
    @AssertTrue(message = "only CRITICAL incidents can be UNDER_REVIEW")
    public boolean isReviewReservedForCritical() {
        return status != IncidentStatus.UNDER_REVIEW || severity == Severity.CRITICAL;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Incident incident && Objects.equals(id, incident.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
