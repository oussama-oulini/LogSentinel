package ma.emsi.logsentinel.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "detection_rule")
public class DetectionRule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    @NotBlank
    @Size(max = 200)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false, length = 40)
    @NotNull
    private RuleType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    @NotNull
    private Severity severity;

    @Column(nullable = false)
    @Positive
    @Max(10_000)
    private int threshold;

    @Column(name = "time_window_minutes", nullable = false)
    @Positive
    @Max(value = 10_080, message = "must be at most one week (10080 minutes)")
    private int timeWindowMinutes;

    @Column(columnDefinition = "text")
    @Size(max = 1000)
    private String pattern;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "created_at", nullable = false)
    @NotNull
    private Instant createdAt;

    public DetectionRule() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public RuleType getType() {
        return type;
    }

    public void setType(RuleType type) {
        this.type = type;
    }

    public Severity getSeverity() {
        return severity;
    }

    public void setSeverity(Severity severity) {
        this.severity = severity;
    }

    public int getThreshold() {
        return threshold;
    }

    public void setThreshold(int threshold) {
        this.threshold = threshold;
    }

    public int getTimeWindowMinutes() {
        return timeWindowMinutes;
    }

    public void setTimeWindowMinutes(int timeWindowMinutes) {
        this.timeWindowMinutes = timeWindowMinutes;
    }

    public String getPattern() {
        return pattern;
    }

    public void setPattern(String pattern) {
        this.pattern = pattern;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * BLOCKED_IP and SENSITIVE_URL rules match on their pattern, so they cannot work without one.
     */
    @AssertTrue(message = "pattern is required for BLOCKED_IP and SENSITIVE_URL rules")
    public boolean isPatternPresentWhenRequired() {
        boolean required = type == RuleType.BLOCKED_IP || type == RuleType.SENSITIVE_URL;
        return !required || (pattern != null && !pattern.isBlank());
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof DetectionRule rule && Objects.equals(id, rule.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
