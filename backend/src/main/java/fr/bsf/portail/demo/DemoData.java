package fr.bsf.portail.demo;

import static fr.bsf.portail.directory.FakeUserDirectory.ALICE;
import static fr.bsf.portail.directory.FakeUserDirectory.DAVID;
import static fr.bsf.portail.directory.FakeUserDirectory.EMILIE;
import static fr.bsf.portail.directory.FakeUserDirectory.FANNY;
import static fr.bsf.portail.directory.FakeUserDirectory.GABRIEL;
import static fr.bsf.portail.directory.FakeUserDirectory.HUGO;
import static fr.bsf.portail.directory.FakeUserDirectory.INES;
import static fr.bsf.portail.directory.FakeUserDirectory.JULES;
import static fr.bsf.portail.directory.FakeUserDirectory.LEO;

import fr.bsf.portail.domain.DecisionRepository;
import fr.bsf.portail.domain.MilestoneContent;
import fr.bsf.portail.domain.MilestoneRepository;
import fr.bsf.portail.domain.Project;
import fr.bsf.portail.domain.ProjectRepository;
import fr.bsf.portail.domain.ProjectStatus;
import fr.bsf.portail.domain.StatusEngine;
import fr.bsf.portail.domain.Subject;
import fr.bsf.portail.domain.SubjectContent;
import fr.bsf.portail.domain.SubjectRepository;
import fr.bsf.portail.domain.SubjectStatus;
import fr.bsf.portail.domain.TeamMember;
import fr.bsf.portail.domain.TeamMemberRepository;
import fr.bsf.portail.program.ProgramService;
import fr.bsf.portail.security.CurrentUser;
import fr.bsf.portail.security.Role;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Données <strong>fictives</strong> pour développer sans attendre les autres : au moins un sujet et un projet à chaque
 * statut. Créées au démarrage si {@code BSF_DEMO_DATA=true}, et seulement dans une base sans aucun sujet. Sans cette
 * variable, cette classe n'est même pas chargée.
 *
 * <p>Tout passe par {@link StatusEngine}, avec une horloge qu'on recule : l'historique obtenu respecte donc les mêmes
 * règles que celui d'un vrai utilisateur.
 */
@Component
@ConditionalOnProperty(name = "bsf.demo-data", havingValue = "true")
class DemoData implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DemoData.class);

    private static final CurrentUser PORTEUR = new CurrentUser(EMILIE, Set.of(Role.PORTEUR));
    private static final CurrentUser RESPONSABLE =
            new CurrentUser(FANNY, Set.of(Role.RESPONSABLE_PEDAGOGIQUE, Role.PORTEUR));
    private static final CurrentUser REFERENT_M2I = new CurrentUser(DAVID, Set.of(Role.REFERENT_M2I));
    private static final CurrentUser REFERENT_MAALSI = new CurrentUser(GABRIEL, Set.of(Role.REFERENT_MAALSI));

    private final SubjectRepository subjects;
    private final TeamMemberRepository members;
    private final StatusEngine engine;
    private final PastClock clock;

    DemoData(
            SubjectRepository subjects,
            ProjectRepository projects,
            MilestoneRepository milestones,
            TeamMemberRepository members,
            DecisionRepository decisions,
            ProgramService programs,
            EntityManager entityManager,
            Clock realClock) {
        this.subjects = subjects;
        this.members = members;
        this.clock = new PastClock(realClock);
        this.engine =
                new StatusEngine(subjects, projects, milestones, members, decisions, programs, entityManager, clock);
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (subjects.count() > 0) {
            LOG.info("Données fictives : la base contient déjà des sujets, rien n'est ajouté.");
            return;
        }
        // Du plus ancien au plus récent : un alternant n'a qu'une affectation à la fois.
        capitalizedProject();
        abandonedProject();
        finishedProject();
        runningProjects();
        projectsWaitingToStart();
        subjectsAtEachStatus();
        LOG.info("Données fictives : {} sujets créés, dont 8 devenus des projets.", subjects.count());
    }

    // --- Projets ---

    private void capitalizedProject() {
        Project project = project(
                210, "Annuaire des anciens alternants", "Les anciens ne se retrouvent plus après l'école.", "M2I");
        assign(project, HUGO, "Développeur back-end", 195);
        move(project, ProjectStatus.EN_COURS, null, REFERENT_M2I, 190);
        move(project, ProjectStatus.TERMINE, null, RESPONSABLE, 130);
        project.writeLessonsLearned("Le découpage en petites livraisons a bien fonctionné. À refaire : écrire les tests"
                + " dès la première semaine.");
        move(project, ProjectStatus.CAPITALISE, null, RESPONSABLE, 125);
    }

    private void abandonedProject() {
        Project project =
                project(124, "Borne d'accueil des visiteurs", "Les visiteurs attendent souvent à l'accueil.", "M2I");
        assign(project, HUGO, "Développeur front-end", 115);
        move(project, ProjectStatus.EN_COURS, null, REFERENT_M2I, 112);
        move(project, ProjectStatus.ABANDONNE, "Le matériel prévu n'est plus disponible.", RESPONSABLE, 95);
    }

    private void finishedProject() {
        Project project = project(
                100,
                "Suivi des prêts de matériel",
                "Les prêts de matériel sont notés sur papier ; des retours sont oubliés.",
                "M2I");
        assign(project, ALICE, "Développeuse back-end", 90);
        assign(project, HUGO, "Product owner", 90);
        move(project, ProjectStatus.EN_COURS, null, REFERENT_M2I, 88);
        move(project, ProjectStatus.TERMINE, null, RESPONSABLE, 55);
    }

    private void runningProjects() {
        Project m2i = project(
                60,
                "Réservation des salles de révision",
                "Les alternants ne savent pas quelles salles sont libres et se déplacent pour rien.",
                "M2I");
        assign(m2i, ALICE, "Développeuse full-stack", 48);
        move(m2i, ProjectStatus.EN_COURS, null, REFERENT_M2I, 45);

        Project maalsi = project(
                58, "Tableau de bord des candidatures", "Le suivi des candidatures tient dans un tableur.", "MAALSI");
        assign(maalsi, INES, "Architecte logiciel", 44);
        move(maalsi, ProjectStatus.EN_COURS, null, REFERENT_MAALSI, 40);
    }

    private void projectsWaitingToStart() {
        Project withTeam =
                project(40, "Boîte à idées des alternants", "Les idées se perdent dans les messageries.", "M2I");
        assign(withTeam, JULES, "Développeur front-end", 20);
        project(38, "Calendrier des soutenances", "Les créneaux changent sans que tous soient prévenus.", "M2I");
        project(36, "Catalogue des formations internes", "Le catalogue est réparti sur plusieurs pages.", "MAALSI");
    }

    /** Cadré, sans équipe. Tout s'est passé dans les jours qui suivent le dépôt. */
    private Project project(int daysAgo, String title, String problem, String programCode) {
        Subject subject = orientedSubject(daysAgo, title, problem, programCode);
        clock.setDaysAgo(daysAgo - 6);
        LocalDate start = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
        return engine.frame(
                subject,
                "Livrer une première version utilisable, testée et documentée.",
                List.of(
                        new MilestoneContent("Maquette validée", "Écrans du parcours principal.", start.plusDays(30)),
                        new MilestoneContent("Version de démonstration", null, start.plusDays(75))),
                referentOf(programCode));
    }

    private void assign(Project project, UUID apprentice, String role, int daysAgo) {
        clock.setDaysAgo(daysAgo);
        CurrentUser referent = referentOf(project.programCode());
        members.save(
                new TeamMember(project, apprentice, role, "Profil adapté au besoin.", referent.id(), clock.instant()));
        if (project.status() == ProjectStatus.CADRE) {
            engine.change(project, ProjectStatus.EQUIPE_AFFECTEE, null, referent);
        }
    }

    private void move(Project project, ProjectStatus to, String reason, CurrentUser user, int daysAgo) {
        clock.setDaysAgo(daysAgo);
        engine.change(project, to, reason, user);
    }

    // --- Sujets ---

    private void subjectsAtEachStatus() {
        orientedSubject(14, "Carte des lieux de stage", "Les alternants cherchent où travaillent les autres.", "M2I");
        orientedSubject(13, "Comparateur d'offres de logement", "Trouver un logement prend du temps.", "MAALSI");

        Subject refused = deposit(30, "Application de covoiturage", "Peu de places de parking.", EMILIE, PORTEUR);
        move(refused, SubjectStatus.REFUSE, "Une solution équivalente existe déjà.", RESPONSABLE, 27);

        Subject postponed =
                deposit(25, "Traduction des supports", "Des supports n'existent qu'en anglais.", LEO, PORTEUR);
        move(postponed, SubjectStatus.AJOURNE, "À revoir au prochain semestre.", RESPONSABLE, 21);

        deposit(12, "Alerte sur les retards de livraison", "Les retards sont découverts trop tard.", LEO, PORTEUR);

        Subject checked =
                deposit(9, "Suivi des tickets d'assistance", "Les demandes sont traitées sans ordre.", LEO, PORTEUR);
        move(checked, SubjectStatus.PREQUALIFIE, null, RESPONSABLE, 6);

        Subject incomplete =
                deposit(8, "Automatisation des comptes rendus", "Les rédiger prend du temps.", LEO, PORTEUR);
        move(
                incomplete,
                SubjectStatus.COMPLEMENT_DEMANDE,
                "Précisez combien de comptes rendus sont rédigés par semaine.",
                RESPONSABLE,
                5);

        // Déposé par la responsable pédagogique : elle le voit dans sa file, sans pouvoir décider (D-053).
        deposit(
                4,
                "Questionnaire de satisfaction",
                "Les retours des alternants arrivent trop tard.",
                FANNY,
                RESPONSABLE);

        deposit(2, "Visite virtuelle des locaux", "Les nouveaux se perdent le premier jour.", EMILIE, PORTEUR);
    }

    private Subject orientedSubject(int daysAgo, String title, String problem, String programCode) {
        Subject subject = deposit(daysAgo, title, problem, EMILIE, PORTEUR);
        move(subject, SubjectStatus.PREQUALIFIE, null, RESPONSABLE, daysAgo - 2);
        clock.setDaysAgo(daysAgo - 3);
        engine.orient(subject, programCode, "Le besoin correspond au contenu de cette formation.", RESPONSABLE);
        return subject;
    }

    private Subject deposit(int daysAgo, String title, String problem, UUID sponsorId, CurrentUser owner) {
        clock.setDaysAgo(daysAgo);
        SubjectContent content = new SubjectContent(
                title,
                problem,
                "Un gain de temps pour toutes les personnes concernées.",
                "Une application web simple, avec sa documentation.",
                null,
                "Données fictives uniquement.",
                "https://exemple.test/cahier-des-charges");
        return engine.deposit(content, sponsorId, "RELATION_CLIENT", owner);
    }

    private void move(Subject subject, SubjectStatus to, String reason, CurrentUser user, int daysAgo) {
        clock.setDaysAgo(daysAgo);
        engine.change(subject, to, reason, user);
    }

    private static CurrentUser referentOf(String programCode) {
        return programCode.equals("M2I") ? REFERENT_M2I : REFERENT_MAALSI;
    }

    /** Une horloge qu'on règle sur une date passée. */
    private static final class PastClock extends Clock {

        private final InstantSource now;
        private Duration delay = Duration.ZERO;

        PastClock(InstantSource now) {
            this.now = now;
        }

        void setDaysAgo(int days) {
            delay = Duration.ofDays(days);
        }

        @Override
        public Instant instant() {
            return now.instant().minus(delay);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            throw new UnsupportedOperationException();
        }
    }
}
