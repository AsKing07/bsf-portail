package fr.bsf.portail.program;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import org.hibernate.annotations.Immutable;

/**
 * Une formation, ou cadre pédagogique (table {@code program}). Donnée de référence : elle ne change que par une
 * migration, d'où {@code @Immutable}.
 */
@Entity
@Immutable
class Program {

    @Id
    private String code;

    private String label;

    private boolean active;

    /** Pour JPA, qui crée l'objet puis remplit ses champs. */
    protected Program() {}

    String code() {
        return code;
    }

    String label() {
        return label;
    }

    boolean active() {
        return active;
    }
}
