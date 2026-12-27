package fr.bsf.portail.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

/**
 * Un projet : un sujet orienté, puis cadré (table {@code project}). Le titre, le problème et le porteur restent sur le
 * sujet, sans copie : {@code project.subject().content().title()}. Le statut ne se change que par {@link StatusEngine}.
 */
@Entity
@DynamicUpdate
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id")
    private Subject subject;

    private String programCode;

    private String objectives;

    @Enumerated(EnumType.STRING)
    private ProjectStatus status;

    private String lessonsLearned;

    private Instant createdAt;

    /** Rempli par la base (trigger) : jamais écrit d'ici. */
    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    private Instant updatedAt;

    /** Pour JPA, qui crée l'objet puis remplit ses champs. */
    protected Project() {}

    /** Réservé à {@link StatusEngine#frame}. La formation est celle du sujet, sans ressaisie (RG-03). */
    Project(Subject subject, String objectives, Instant createdAt) {
        this.subject = subject;
        this.programCode = subject.programCode();
        this.objectives = objectives;
        this.status = ProjectStatus.CADRE;
        this.createdAt = createdAt;
    }

    /** Le retour d'expérience, obligatoire avant de capitaliser (RG-18). */
    public void writeLessonsLearned(String text) {
        lessonsLearned = text;
    }

    /** Réservé à {@link StatusEngine}, qui vérifie d'abord que le changement est permis. */
    void moveTo(ProjectStatus newStatus) {
        status = newStatus;
    }

    public UUID id() {
        return id;
    }

    public Subject subject() {
        return subject;
    }

    public String programCode() {
        return programCode;
    }

    public String objectives() {
        return objectives;
    }

    public ProjectStatus status() {
        return status;
    }

    public String lessonsLearned() {
        return lessonsLearned;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
