package fr.bsf.portail.domain;

import static fr.bsf.portail.domain.ProjectStatus.ABANDONNE;
import static fr.bsf.portail.domain.ProjectStatus.CADRE;
import static fr.bsf.portail.domain.ProjectStatus.CAPITALISE;
import static fr.bsf.portail.domain.ProjectStatus.EN_COURS;
import static fr.bsf.portail.domain.ProjectStatus.EQUIPE_AFFECTEE;
import static fr.bsf.portail.domain.ProjectStatus.TERMINE;
import static fr.bsf.portail.domain.SubjectStatus.AJOURNE;
import static fr.bsf.portail.domain.SubjectStatus.COMPLEMENT_DEMANDE;
import static fr.bsf.portail.domain.SubjectStatus.DEPOSE;
import static fr.bsf.portail.domain.SubjectStatus.ORIENTE;
import static fr.bsf.portail.domain.SubjectStatus.PREQUALIFIE;
import static fr.bsf.portail.domain.SubjectStatus.REFUSE;

import fr.bsf.portail.security.CurrentUser;
import fr.bsf.portail.security.Role;
import java.util.List;
import java.util.UUID;

/**
 * Un changement de statut permis, et qui le déclenche. Les deux listes ci-dessous sont la règle (D-048, amendée par
 * D-054) : ce qui n'y figure pas est refusé. Changer la règle, c'est changer une ligne ici.
 */
record Transition<S extends Enum<S>>(S from, S to, Actor actor) {

    /** Qui agit. L'administrateur n'y est pas : il n'a aucun droit métier. */
    enum Actor {
        PORTEUR,
        RESPONSABLE_PEDAGOGIQUE,
        REFERENT_DU_CADRE;

        /**
         * Le porteur n'agit que sur son propre sujet. Les deux autres décident, donc jamais sur un sujet dont ils sont
         * eux-mêmes le porteur (D-053).
         */
        boolean is(CurrentUser user, UUID ownerId, String programCode) {
            boolean owner = user.id().equals(ownerId);
            return switch (this) {
                case PORTEUR -> owner;
                case RESPONSABLE_PEDAGOGIQUE -> !owner && user.has(Role.RESPONSABLE_PEDAGOGIQUE);
                case REFERENT_DU_CADRE -> !owner && user.isReferentOf(programCode);
            };
        }
    }

    static final List<Transition<SubjectStatus>> OF_SUBJECT = List.of(
            new Transition<>(DEPOSE, COMPLEMENT_DEMANDE, Actor.RESPONSABLE_PEDAGOGIQUE),
            new Transition<>(COMPLEMENT_DEMANDE, DEPOSE, Actor.PORTEUR),
            new Transition<>(DEPOSE, PREQUALIFIE, Actor.RESPONSABLE_PEDAGOGIQUE),
            new Transition<>(PREQUALIFIE, ORIENTE, Actor.RESPONSABLE_PEDAGOGIQUE),
            new Transition<>(DEPOSE, AJOURNE, Actor.RESPONSABLE_PEDAGOGIQUE),
            new Transition<>(PREQUALIFIE, AJOURNE, Actor.RESPONSABLE_PEDAGOGIQUE),
            new Transition<>(AJOURNE, DEPOSE, Actor.RESPONSABLE_PEDAGOGIQUE),
            new Transition<>(DEPOSE, REFUSE, Actor.RESPONSABLE_PEDAGOGIQUE),
            new Transition<>(PREQUALIFIE, REFUSE, Actor.RESPONSABLE_PEDAGOGIQUE));

    static final List<Transition<ProjectStatus>> OF_PROJECT = List.of(
            new Transition<>(CADRE, EQUIPE_AFFECTEE, Actor.REFERENT_DU_CADRE),
            new Transition<>(EQUIPE_AFFECTEE, EN_COURS, Actor.REFERENT_DU_CADRE),
            new Transition<>(EN_COURS, TERMINE, Actor.RESPONSABLE_PEDAGOGIQUE),
            new Transition<>(EN_COURS, ABANDONNE, Actor.RESPONSABLE_PEDAGOGIQUE),
            new Transition<>(TERMINE, CAPITALISE, Actor.RESPONSABLE_PEDAGOGIQUE));
}
