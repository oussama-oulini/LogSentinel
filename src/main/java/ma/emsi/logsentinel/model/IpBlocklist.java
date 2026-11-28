package ma.emsi.logsentinel.model;

import java.time.Instant;
import java.util.Objects;

public class IpBlocklist {
    private Long id;
    private String ipAddress;
    private String reason;
    private AppUser blockedBy;
    private Instant blockedAt;
    private Instant expiresAt;

    public IpBlocklist() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public AppUser getBlockedBy() {
        return blockedBy;
    }

    public void setBlockedBy(AppUser blockedBy) {
        this.blockedBy = blockedBy;
    }

    public Instant getBlockedAt() {
        return blockedAt;
    }

    public void setBlockedAt(Instant blockedAt) {
        this.blockedAt = blockedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof IpBlocklist entry
                && Objects.equals(id, entry.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
