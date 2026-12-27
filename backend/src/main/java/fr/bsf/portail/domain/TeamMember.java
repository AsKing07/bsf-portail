package fr.bsf.portail.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.DynamicUpdate;

/**
 * L'affectation d'un alternant à un projet, du jour où il arrive au jour où il part (table {@code team_member}). Un
 * retrait est daté, jamais effacé (RG-12) : un alternant qui revient reçoit une nouvelle affectation.
 */
@Entity
@DynamicUpdate
public class TeamMember {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id")
    private Project project;

    private UUID userId;

    private String projectRole;

    private Instant assignedAt;

    private UUID assignedBy;

    private String reason;

    private Instant removedAt;

    private UUID removedBy;

    private String removalReason;

    /** Pour JPA, qui crée l'objet puis remplit ses champs. */
    protected TeamMember() {}

    public TeamMember(
            Project project, UUID userId, String projectRole, String reason, UUID assignedBy, Instant assignedAt) {
        this.project = project;
        this.userId = userId;
        this.projectRole = projectRole;
        this.reason = reason;
        this.assignedBy = assignedBy;
        this.assignedAt = assignedAt;
    }

    /** Termine l'affectation. Sans effet si elle l'est déjà : la première date reste. */
    public void remove(String why, UUID by, Instant at) {
        if (isActive()) {
            removalReason = why;
            removedBy = by;
            removedAt = at;
        }
    }

    public boolean isActive() {
        return removedAt == null;
    }

    public UUID id() {
        return id;
    }

    public Project project() {
        return project;
    }

    public UUID userId() {
        return userId;
    }

    public String projectRole() {
        return projectRole;
    }

    public Instant assignedAt() {
        return assignedAt;
    }

    public UUID assignedBy() {
        return assignedBy;
    }

    public String reason() {
        return reason;
    }

    public Instant removedAt() {
        return removedAt;
    }

    public UUID removedBy() {
        return removedBy;
    }

    public String removalReason() {
        return removalReason;
    }
}
