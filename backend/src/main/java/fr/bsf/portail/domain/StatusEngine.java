package fr.bsf.portail.domain;

import fr.bsf.portail.api.ApiException;
import fr.bsf.portail.domain.Transition.Actor;
import fr.bsf.portail.program.ProgramService;
import fr.bsf.portail.security.CurrentUser;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Le seul endroit où un statut change. Chaque méthode vérifie que le changement est permis, que l'appelant en a le
 * droit et que le motif est là, puis écrit le nouveau statut <strong>et</strong> la ligne d'historique ensemble (RG-14).
 *
 * <p>À appeler depuis un service {@code @Transactional}. Un refus lève une {@link ApiException}, et rien n'est écrit :
 *
 * <ul>
 *   <li>403 : l'appelant n'a pas ce droit, ou il est le porteur du sujet (D-053) ;
 *   <li>409 : le changement n'existe pas depuis le statut actuel ;
 *   <li>400 : le motif obligatoire manque.
 * </ul>
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class StatusEngine {

    private final SubjectRepository subjects;
    private final ProjectRepository projects;
    private final MilestoneRepository milestones;
    private final TeamMemberRepository members;
    private final DecisionRepository decisions;
    private final ProgramService programs;
    private final EntityManager entityManager;
    private final Clock clock;

    public StatusEngine(
            SubjectRepository subjects,
            ProjectRepository projects,
            MilestoneRepository milestones,
            TeamMemberRepository members,
            DecisionRepository decisions,
            ProgramService programs,
            EntityManager entityManager,
            Clock clock) {
        this.subjects = subjects;
        this.projects = projects;
        this.milestones = milestones;
        this.members = members;
        this.decisions = decisions;
        this.programs = programs;
        this.entityManager = entityManager;
        this.clock = clock;
    }

    // --- Sujet ---

    /** Dépose un sujet au nom de l'appelant, qui en devient le porteur. */
    public Subject deposit(SubjectContent content, UUID sponsorId, String entityCode, CurrentUser owner) {
        Instant now = clock.instant();
        Subject subject = subjects.save(new Subject(content, owner.id(), sponsorId, entityCode, now));
        decisions.save(Decision.about(subject, null, null, owner.id(), now));
        entityManager.flush();
        return subject;
    }

    /** Change le statut d'un sujet. Pour l'orienter, voir {@link #orient} : il faut aussi choisir la formation. */
    public void change(Subject subject, SubjectStatus to, String reason, CurrentUser user) {
        if (to == SubjectStatus.ORIENTE) {
            throw ApiException.invalidField("status", "orienter demande de choisir une formation");
        }
        SubjectStatus before = checkSubject(subject, to, user);
        String checkedReason = checkReason(to.requiresReason(), reason);
        subject.moveTo(to);
        record(Decision.about(subject, before, checkedReason, user.id(), clock.instant()));
    }

    /** Oriente un sujet préqualifié vers une formation. Le motif est toujours obligatoire (D-026). */
    public void orient(Subject subject, String programCode, String reason, CurrentUser user) {
        SubjectStatus before = checkSubject(subject, SubjectStatus.ORIENTE, user);
        String checkedReason = checkReason(true, reason);
        if (!programs.isOpen(programCode)) {
            throw ApiException.invalidField("programCode", "formation inconnue ou fermée");
        }
        subject.orientTo(programCode);
        record(Decision.about(subject, before, checkedReason, user.id(), clock.instant()));
    }

    /**
     * Les statuts que cet utilisateur peut donner maintenant à ce sujet. À renvoyer au front pour qu'il n'affiche que
     * les boutons utiles, sans réécrire la règle de son côté.
     */
    @Transactional(propagation = Propagation.SUPPORTS)
    public Set<SubjectStatus> possible(Subject subject, CurrentUser user) {
        return possible(Transition.OF_SUBJECT, subject.status(), subject.ownerId(), subject.programCode(), user);
    }

    // --- Projet ---

    /**
     * Cadre un sujet orienté : il devient un projet, avec ses jalons (RG-01, RG-17). Réservé au référent de la formation
     * choisie, ou à la responsable pédagogique (D-054).
     */
    public Project frame(Subject subject, String objectives, List<MilestoneContent> plan, CurrentUser user) {
        lock(subject);
        if (!canFrame(subject, user)) {
            throw refusal(subject, user);
        }
        if (subject.status() != SubjectStatus.ORIENTE) {
            throw ApiException.conflict("CHANGEMENT_IMPOSSIBLE", "Seul un sujet orienté peut être cadré.");
        }
        if (projects.findBySubjectId(subject.id()).isPresent()) {
            throw ApiException.conflict("SUJET_DEJA_CADRE", "Ce sujet est déjà devenu un projet.");
        }
        if (plan.isEmpty()) {
            throw ApiException.invalidField("milestones", "au moins un jalon est obligatoire");
        }
        Instant now = clock.instant();
        Project project = projects.save(new Project(subject, objectives, now));
        plan.forEach((content) -> milestones.save(new Milestone(project, content, now)));
        record(Decision.about(project, null, null, user.id(), now));
        return project;
    }

    /** L'appelant peut-il cadrer ce sujet ? Ne dit rien de son statut. */
    @Transactional(propagation = Propagation.SUPPORTS)
    public boolean canFrame(Subject subject, CurrentUser user) {
        return Actor.REFERENT_DU_CADRE.is(user, subject.ownerId(), subject.programCode())
                || Actor.RESPONSABLE_PEDAGOGIQUE.is(user, subject.ownerId(), subject.programCode());
    }

    /**
     * Change le statut d'un projet. Le clôturer libère son équipe : chaque affectation en cours se termine à cet instant
     * (RG-10).
     */
    public void change(Project project, ProjectStatus to, String reason, CurrentUser user) {
        lock(project);
        Subject subject = project.subject();
        ProjectStatus before = project.status();
        check(Transition.OF_PROJECT, before, to, subject, project.programCode(), user);
        String checkedReason = checkReason(to.requiresReason(), reason);
        if (to == ProjectStatus.CAPITALISE && isBlank(project.lessonsLearned())) {
            throw ApiException.invalidField("lessonsLearned", "obligatoire pour capitaliser");
        }
        Instant now = clock.instant();
        project.moveTo(to);
        if (to.isClosed()) {
            members.findByProjectIdAndRemovedAtIsNullOrderByAssignedAt(project.id())
                    .forEach((member) -> member.remove("Projet clôturé.", user.id(), now));
        }
        record(Decision.about(project, before, checkedReason, user.id(), now));
    }

    /** Les statuts que cet utilisateur peut donner maintenant à ce projet. Même usage que pour un sujet. */
    @Transactional(propagation = Propagation.SUPPORTS)
    public Set<ProjectStatus> possible(Project project, CurrentUser user) {
        UUID ownerId = project.subject().ownerId();
        return possible(Transition.OF_PROJECT, project.status(), ownerId, project.programCode(), user);
    }

    // --- Règles communes ---

    private SubjectStatus checkSubject(Subject subject, SubjectStatus to, CurrentUser user) {
        lock(subject);
        check(Transition.OF_SUBJECT, subject.status(), to, subject, subject.programCode(), user);
        return subject.status();
    }

    /** Le droit d'abord : quelqu'un qui n'a pas ce droit n'apprend rien du statut actuel. */
    private static <S extends Enum<S>> void check(
            List<Transition<S>> rules, S from, S to, Subject subject, String programCode, CurrentUser user) {
        List<Transition<S>> towards =
                rules.stream().filter((rule) -> rule.to() == to).toList();
        List<Transition<S>> mine = towards.stream()
                .filter((rule) -> rule.actor().is(user, subject.ownerId(), programCode))
                .toList();
        if (!towards.isEmpty() && mine.isEmpty()) {
            throw refusal(subject, user);
        }
        if (towards.stream().noneMatch((rule) -> rule.from() == from)) {
            throw ApiException.conflict(
                    "CHANGEMENT_IMPOSSIBLE", "Ce changement n'est pas possible depuis le statut actuel.");
        }
        if (mine.stream().noneMatch((rule) -> rule.from() == from)) {
            throw refusal(subject, user);
        }
    }

    private static <S extends Enum<S>> Set<S> possible(
            List<Transition<S>> rules, S from, UUID ownerId, String programCode, CurrentUser user) {
        return rules.stream()
                .filter((rule) -> rule.from() == from && rule.actor().is(user, ownerId, programCode))
                .map(Transition::to)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static ApiException refusal(Subject subject, CurrentUser user) {
        return ApiException.forbidden(
                user.id().equals(subject.ownerId())
                        ? "Vous êtes le porteur de ce sujet : une autre personne doit décider."
                        : "Vous n'avez pas le droit de prendre cette décision.");
    }

    private static String checkReason(boolean required, String reason) {
        if (isBlank(reason)) {
            if (required) {
                throw ApiException.invalidField("reason", "obligatoire pour cette décision");
            }
            return null;
        }
        return reason.strip();
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    /**
     * Relit le statut en base et réserve la ligne jusqu'à la fin de la transaction. Deux personnes qui décident en même
     * temps passent l'une après l'autre : la seconde voit la décision de la première. Les modifications déjà faites sur
     * l'objet sont envoyées avant, donc conservées.
     */
    private void lock(Object entity) {
        entityManager.flush();
        entityManager.refresh(entity, LockModeType.PESSIMISTIC_WRITE);
    }

    /** Envoie tout de suite les écritures : la base vérifie ses contraintes ici, et dans cet ordre. */
    private void record(Decision decision) {
        decisions.save(decision);
        entityManager.flush();
    }
}
