package fr.bsf.portail.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/**
 * Une ligne de l'historique (table {@code decision}) : qui a changé quel statut, quand et pourquoi. Écrite par
 * {@link StatusEngine} seulement, et jamais modifiée ensuite : la base le refuse (RG-14).
 */
@Entity
@Immutable
public class Decision {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID subjectId;

    private UUID projectId;

    private String statusBefore;

    private String statusAfter;

    private String reason;

    private UUID authorId;

    private Instant createdAt;

    /** Pour JPA, qui crée l'objet puis remplit ses champs. */
    protected Decision() {}

    private Decision(
            UUID subjectId,
            UUID projectId,
            Enum<?> before,
            Enum<?> after,
            String reason,
            UUID authorId,
            Instant createdAt) {
        this.subjectId = subjectId;
        this.projectId = projectId;
        this.statusBefore = before == null ? null : before.name();
        this.statusAfter = after.name();
        this.reason = reason;
        this.authorId = authorId;
        this.createdAt = createdAt;
    }

    /** @param before {@code null} au dépôt : le sujet n'existait pas. */
    static Decision about(Subject subject, SubjectStatus before, String reason, UUID authorId, Instant at) {
        return new Decision(subject.id(), null, before, subject.status(), reason, authorId, at);
    }

    /** @param before {@code null} au cadrage : le projet n'existait pas. */
    static Decision about(Project project, ProjectStatus before, String reason, UUID authorId, Instant at) {
        return new Decision(null, project.id(), before, project.status(), reason, authorId, at);
    }

    public UUID id() {
        return id;
    }

    /** {@code null} si la décision porte sur un projet. */
    public UUID subjectId() {
        return subjectId;
    }

    /** {@code null} si la décision porte sur un sujet. */
    public UUID projectId() {
        return projectId;
    }

    /** {@code null} pour la première ligne : dépôt d'un sujet, cadrage d'un projet. */
    public String statusBefore() {
        return statusBefore;
    }

    public String statusAfter() {
        return statusAfter;
    }

    public String reason() {
        return reason;
    }

    public UUID authorId() {
        return authorId;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
