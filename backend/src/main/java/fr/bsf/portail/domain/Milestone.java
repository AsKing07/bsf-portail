package fr.bsf.portail.domain;

import fr.bsf.portail.api.ApiException;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.DynamicUpdate;

/** Un jalon d'un projet (table {@code milestone}). Il n'a pas de statut : l'avancement se lit dans les livrables. */
@Entity
@DynamicUpdate
public class Milestone {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id")
    private Project project;

    private String title;

    private String description;

    private LocalDate dueDate;

    private Instant createdAt;

    /** Pour JPA, qui crée l'objet puis remplit ses champs. */
    protected Milestone() {}

    public Milestone(Project project, MilestoneContent content, Instant createdAt) {
        this.project = project;
        this.title = content.title();
        this.description = content.description();
        this.dueDate = content.dueDate();
        this.createdAt = createdAt;
    }

    /** Possible tant que le projet n'est pas clôturé (D-108). Qui en a le droit se vérifie dans le service. */
    public void edit(MilestoneContent content) {
        if (project.status().isClosed()) {
            throw ApiException.conflict("PROJET_CLOTURE", "Ce projet est clôturé : ses jalons ne se modifient plus.");
        }
        title = content.title();
        description = content.description();
        dueDate = content.dueDate();
    }

    public UUID id() {
        return id;
    }

    public Project project() {
        return project;
    }

    public String title() {
        return title;
    }

    public String description() {
        return description;
    }

    public LocalDate dueDate() {
        return dueDate;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
