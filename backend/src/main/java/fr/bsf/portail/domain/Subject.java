package fr.bsf.portail.domain;

import fr.bsf.portail.api.ApiException;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

/**
 * Un sujet déposé (table {@code subject}). Son statut ne se change que par {@link StatusEngine} : aucune méthode
 * publique ne le permet ici.
 */
@Entity
@DynamicUpdate // n'écrit que les colonnes modifiées : un ancien statut n'écrase jamais le nouveau
public class Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Embedded
    private SubjectContent content;

    private UUID ownerId;

    private UUID sponsorId;

    private String entityCode;

    @Enumerated(EnumType.STRING)
    private SubjectStatus status;

    private String programCode;

    private Instant createdAt;

    /** Rempli par la base (trigger) : jamais écrit d'ici. */
    @Generated(event = {EventType.INSERT, EventType.UPDATE})
    private Instant updatedAt;

    /** Pour JPA, qui crée l'objet puis remplit ses champs. */
    protected Subject() {}

    Subject(SubjectContent content, UUID ownerId, UUID sponsorId, String entityCode, Instant createdAt) {
        this.content = content;
        this.ownerId = ownerId;
        this.sponsorId = sponsorId;
        this.entityCode = entityCode;
        this.status = SubjectStatus.DEPOSE;
        this.createdAt = createdAt;
    }

    /** Le porteur corrige son sujet. Refusé dès que le sujet est préqualifié, orienté, ajourné ou refusé (RG-04). */
    public void edit(SubjectContent newContent, UUID newSponsorId, String newEntityCode) {
        if (!isEditable()) {
            throw ApiException.conflict("SUJET_NON_MODIFIABLE", "Ce sujet ne peut plus être modifié.");
        }
        content = newContent;
        sponsorId = newSponsorId;
        entityCode = newEntityCode;
    }

    public boolean isEditable() {
        return status == SubjectStatus.DEPOSE || status == SubjectStatus.COMPLEMENT_DEMANDE;
    }

    /** Réservé à {@link StatusEngine}, qui vérifie d'abord que le changement est permis. */
    void moveTo(SubjectStatus newStatus) {
        status = newStatus;
    }

    /** Réservé à {@link StatusEngine} : la formation et le statut se posent ensemble, une fois pour toutes (RG-02). */
    void orientTo(String newProgramCode) {
        programCode = newProgramCode;
        status = SubjectStatus.ORIENTE;
    }

    public UUID id() {
        return id;
    }

    public SubjectContent content() {
        return content;
    }

    /** Le porteur : l'utilisateur de {@code bsf-auth} qui a déposé le sujet. */
    public UUID ownerId() {
        return ownerId;
    }

    public UUID sponsorId() {
        return sponsorId;
    }

    public String entityCode() {
        return entityCode;
    }

    public SubjectStatus status() {
        return status;
    }

    /** {@code null} tant que le sujet n'est pas orienté. */
    public String programCode() {
        return programCode;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
