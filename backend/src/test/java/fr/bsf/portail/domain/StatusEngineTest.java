package fr.bsf.portail.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import fr.bsf.portail.PortailApplication;
import fr.bsf.portail.api.ApiException;
import fr.bsf.portail.db.TestPostgres;
import fr.bsf.portail.security.CurrentUser;
import fr.bsf.portail.security.Role;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** BSF-102 — Le moteur de statuts, sur un vrai PostgreSQL 18. */
class StatusEngineTest {

    private static final CurrentUser PORTEUR = user(Role.PORTEUR);
    private static final CurrentUser AUTRE_PORTEUR = user(Role.PORTEUR);
    private static final CurrentUser RESPONSABLE = user(Role.RESPONSABLE_PEDAGOGIQUE);
    private static final CurrentUser REFERENT_M2I = user(Role.REFERENT_M2I);
    private static final CurrentUser REFERENT_MAALSI = user(Role.REFERENT_MAALSI);
    private static final CurrentUser ADMINISTRATEUR = user(Role.ADMINISTRATEUR);
    private static final CurrentUser ALTERNANT = user(Role.ALTERNANT);

    /** Le porteur, qui a aussi tous les rôles de décision : il ne doit rien y gagner (D-053). */
    private static final CurrentUser PORTEUR_ET_DECIDEUR =
            new CurrentUser(PORTEUR.id(), Set.of(Role.PORTEUR, Role.RESPONSABLE_PEDAGOGIQUE, Role.REFERENT_M2I));

    private static final Map<String, CurrentUser> EVERYONE = Map.of(
            "porteur", PORTEUR,
            "autre porteur", AUTRE_PORTEUR,
            "responsable", RESPONSABLE,
            "référent M2I", REFERENT_M2I,
            "référent MAALSI", REFERENT_MAALSI,
            "administrateur", ADMINISTRATEUR,
            "alternant", ALTERNANT,
            "porteur et décideur", PORTEUR_ET_DECIDEUR);

    /** Recopié de D-048 et D-054, exprès : si la règle change dans le code, ce test doit le dire. */
    private static final Set<String> ALLOWED_ON_SUBJECT = Set.of(
            "DEPOSE > COMPLEMENT_DEMANDE : responsable",
            "COMPLEMENT_DEMANDE > DEPOSE : porteur",
            "COMPLEMENT_DEMANDE > DEPOSE : porteur et décideur",
            "DEPOSE > PREQUALIFIE : responsable",
            "PREQUALIFIE > ORIENTE : responsable",
            "DEPOSE > AJOURNE : responsable",
            "PREQUALIFIE > AJOURNE : responsable",
            "DEPOSE > REFUSE : responsable",
            "PREQUALIFIE > REFUSE : responsable",
            "AJOURNE > DEPOSE : responsable");

    private static final Set<String> ALLOWED_ON_M2I_PROJECT = Set.of(
            "CADRE > EQUIPE_AFFECTEE : référent M2I",
            "EQUIPE_AFFECTEE > EN_COURS : référent M2I",
            "EN_COURS > TERMINE : responsable",
            "EN_COURS > ABANDONNE : responsable",
            "TERMINE > CAPITALISE : responsable");

    private static final List<MilestoneContent> PLAN =
            List.of(new MilestoneContent("Maquette", null, LocalDate.of(2027, 2, 1)));

    private static TestPostgres.Database database;
    private static ConfigurableApplicationContext application;
    private static StatusEngine engine;
    private static TransactionTemplate transaction;

    @BeforeAll
    static void start() throws Exception {
        database = TestPostgres.newDatabase();
        application = SpringApplication.run(
                PortailApplication.class, database.applicationArguments("--AUTH_ISSUER_URL=http://auth.exemple.test"));
        engine = application.getBean(StatusEngine.class);
        transaction = new TransactionTemplate(application.getBean(PlatformTransactionManager.class));
    }

    @AfterAll
    static void stop() throws Exception {
        if (application != null) {
            application.close();
        }
        database.close();
    }

    // --- Qui peut faire quoi : toutes les combinaisons ---

    @Test
    void sujetSeulsLesChangementsPrevusPassent() {
        List<String> accepted = new ArrayList<>();
        for (SubjectStatus from : SubjectStatus.values()) {
            for (SubjectStatus to : SubjectStatus.values()) {
                EVERYONE.forEach((name, user) -> rollback(() -> {
                    Subject subject = subjectAt(from);
                    int history = history(subject).size();
                    boolean passed = passes(() -> move(subject, to, user));
                    String attempt = from + " > " + to + " : " + name;
                    if (passed) {
                        accepted.add(attempt);
                    }
                    assertThat(subject.status()).as(attempt).isEqualTo(passed ? to : from);
                    assertThat(history(subject)).as(attempt).hasSize(passed ? history + 1 : history);
                    assertThat(engine.possible(subjectAt(from), user).contains(to))
                            .as("bouton affiché : " + attempt)
                            .isEqualTo(passed);
                }));
            }
        }
        assertThat(accepted).containsExactlyInAnyOrderElementsOf(ALLOWED_ON_SUBJECT);
    }

    @Test
    void projetSeulsLesChangementsPrevusPassent() {
        List<String> accepted = new ArrayList<>();
        for (ProjectStatus from : ProjectStatus.values()) {
            for (ProjectStatus to : ProjectStatus.values()) {
                EVERYONE.forEach((name, user) -> rollback(() -> {
                    Project project = projectAt(from);
                    boolean passed = passes(() -> engine.change(project, to, "Motif", user));
                    String attempt = from + " > " + to + " : " + name;
                    if (passed) {
                        accepted.add(attempt);
                    }
                    assertThat(project.status()).as(attempt).isEqualTo(passed ? to : from);
                    assertThat(engine.possible(projectAt(from), user).contains(to))
                            .as("bouton affiché : " + attempt)
                            .isEqualTo(passed);
                }));
            }
        }
        assertThat(accepted).containsExactlyInAnyOrderElementsOf(ALLOWED_ON_M2I_PROJECT);
    }

    @Test
    void cadrageReserveAuReferentDeLaFormationOuAuResponsable() {
        List<String> accepted = new ArrayList<>();
        EVERYONE.forEach((name, user) -> rollback(() -> {
            Subject subject = subjectAt(SubjectStatus.ORIENTE);
            boolean passed = passes(() -> engine.frame(subject, "Objectifs", PLAN, user));
            assertThat(engine.canFrame(subject, user)).as(name).isEqualTo(passed);
            if (passed) {
                accepted.add(name);
            }
        }));
        assertThat(accepted).containsExactlyInAnyOrder("référent M2I", "responsable");
    }

    // --- Le bon refus ---

    @Test
    void leDroitManquantPasseAvantLeStatut() {
        rollback(() -> {
            Subject subject = subjectAt(SubjectStatus.REFUSE);
            assertRefused(() -> move(subject, SubjectStatus.PREQUALIFIE, REFERENT_M2I), HttpStatus.FORBIDDEN, null);
            assertRefused(() -> move(subject, SubjectStatus.PREQUALIFIE, RESPONSABLE), HttpStatus.CONFLICT, null);
        });
    }

    @Test
    void lePorteurSaitPourquoiIlNePeutPasDecider() {
        rollback(() -> assertRefused(
                () -> move(subjectAt(SubjectStatus.DEPOSE), SubjectStatus.PREQUALIFIE, PORTEUR_ET_DECIDEUR),
                HttpStatus.FORBIDDEN,
                "Vous êtes le porteur de ce sujet : une autre personne doit décider."));
    }

    @Test
    void motifObligatoire() {
        for (SubjectStatus to :
                List.of(SubjectStatus.COMPLEMENT_DEMANDE, SubjectStatus.AJOURNE, SubjectStatus.REFUSE)) {
            rollback(() ->
                    assertReasonRequired(() -> engine.change(subjectAt(SubjectStatus.DEPOSE), to, "  ", RESPONSABLE)));
        }
        rollback(() -> assertReasonRequired(
                () -> engine.orient(subjectAt(SubjectStatus.PREQUALIFIE), "M2I", null, RESPONSABLE)));
        rollback(() -> assertReasonRequired(
                () -> engine.change(projectAt(ProjectStatus.EN_COURS), ProjectStatus.ABANDONNE, null, RESPONSABLE)));
    }

    @Test
    void motifFacultatifAilleurs() {
        rollback(() -> {
            Subject subject = subjectAt(SubjectStatus.DEPOSE);
            engine.change(subject, SubjectStatus.PREQUALIFIE, " ", RESPONSABLE);
            assertThat(history(subject).getLast().reason()).isNull();
        });
    }

    // --- Ce qui est écrit ---

    @Test
    void lHistoriqueRaconteToutLeParcours() {
        rollback(() -> {
            Subject subject = subjectAt(SubjectStatus.ORIENTE);
            assertThat(history(subject))
                    .extracting(Decision::statusBefore, Decision::statusAfter, Decision::authorId, Decision::reason)
                    .containsExactly(
                            tuple(null, "DEPOSE", PORTEUR.id(), null),
                            tuple("DEPOSE", "PREQUALIFIE", RESPONSABLE.id(), "Motif"),
                            tuple("PREQUALIFIE", "ORIENTE", RESPONSABLE.id(), "Motif"));
            assertThat(subject.programCode()).isEqualTo("M2I");
        });
    }

    @Test
    void orienterVersUneFormationInconnue() {
        rollback(() -> assertRefused(
                () -> engine.orient(subjectAt(SubjectStatus.PREQUALIFIE), "AUTRE", "Motif", RESPONSABLE),
                HttpStatus.BAD_REQUEST,
                "Champ programCode : formation inconnue ou fermée."));
    }

    @Test
    void cadrerCreeLeProjetEtSesJalonsUneSeuleFois() {
        rollback(() -> {
            Subject subject = subjectAt(SubjectStatus.ORIENTE);
            Project project = engine.frame(subject, "Objectifs", PLAN, REFERENT_M2I);
            assertThat(project.programCode()).isEqualTo("M2I");
            assertThat(application
                            .getBean(MilestoneRepository.class)
                            .findByProjectIdOrderByDueDateAscTitleAsc(project.id()))
                    .hasSize(1);
            assertThat(application.getBean(DecisionRepository.class).findByProjectIdOrderByCreatedAt(project.id()))
                    .extracting(Decision::statusAfter)
                    .containsExactly("CADRE");
            assertRefused(
                    () -> engine.frame(subject, "Objectifs", PLAN, REFERENT_M2I),
                    HttpStatus.CONFLICT,
                    "Ce sujet est déjà devenu un projet.");
        });
    }

    @Test
    void cadrerSansJalonOuTropTot() {
        rollback(() -> assertRefused(
                () -> engine.frame(subjectAt(SubjectStatus.ORIENTE), "Objectifs", List.of(), REFERENT_M2I),
                HttpStatus.BAD_REQUEST,
                "Champ milestones : au moins un jalon est obligatoire."));
        rollback(() -> assertRefused(
                () -> engine.frame(subjectAt(SubjectStatus.PREQUALIFIE), "Objectifs", PLAN, RESPONSABLE),
                HttpStatus.CONFLICT,
                "Seul un sujet orienté peut être cadré."));
    }

    @Test
    void cloturerLibereLEquipe() {
        for (ProjectStatus closing : List.of(ProjectStatus.TERMINE, ProjectStatus.ABANDONNE)) {
            rollback(() -> {
                Project project = projectAt(ProjectStatus.EN_COURS);
                TeamMemberRepository members = application.getBean(TeamMemberRepository.class);
                UUID apprentice = UUID.randomUUID();
                members.save(new TeamMember(
                        project, apprentice, "Développeur", "Motif", REFERENT_M2I.id(), project.createdAt()));
                engine.change(project, closing, "Motif", RESPONSABLE);
                assertThat(members.findByUserIdAndRemovedAtIsNull(apprentice)).isEmpty();
                TeamMember former =
                        members.findByProjectIdOrderByAssignedAt(project.id()).getFirst();
                assertThat(former.removedBy()).isEqualTo(RESPONSABLE.id());
                assertThat(former.removalReason()).isEqualTo("Projet clôturé.");
            });
        }
    }

    @Test
    void capitaliserDemandeUnRetourDExperience() {
        rollback(() -> {
            Project project = projectAt(ProjectStatus.EN_COURS);
            engine.change(project, ProjectStatus.TERMINE, null, RESPONSABLE);
            assertRefused(
                    () -> engine.change(project, ProjectStatus.CAPITALISE, null, RESPONSABLE),
                    HttpStatus.BAD_REQUEST,
                    "Champ lessonsLearned : obligatoire pour capitaliser.");
        });
    }

    // --- Modifier un sujet, un jalon ---

    @Test
    void unSujetNeSeModifieQueDeposeOuACompleter() {
        SubjectContent content = content("Nouveau titre");
        for (SubjectStatus status : SubjectStatus.values()) {
            rollback(() -> {
                Subject subject = subjectAt(status);
                boolean editable = status == SubjectStatus.DEPOSE || status == SubjectStatus.COMPLEMENT_DEMANDE;
                assertThat(passes(() -> subject.edit(content, PORTEUR.id(), "DIGITAL")))
                        .as(status.name())
                        .isEqualTo(editable);
            });
        }
    }

    /** Corriger puis resoumettre, dans la même transaction : la relecture du statut ne perd pas la correction. */
    @Test
    void laCorrectionEstConserveeAuDepot() {
        UUID id = commit((subject) -> engine.change(subject, SubjectStatus.COMPLEMENT_DEMANDE, "Motif", RESPONSABLE));
        transaction.executeWithoutResult((status) -> {
            Subject subject = find(id);
            subject.edit(content("Titre corrigé"), PORTEUR.id(), "DIGITAL");
            engine.change(subject, SubjectStatus.DEPOSE, null, PORTEUR);
        });
        transaction.executeWithoutResult((status) -> {
            assertThat(find(id).content().title()).isEqualTo("Titre corrigé");
            assertThat(find(id).status()).isEqualTo(SubjectStatus.DEPOSE);
            assertThat(find(id).updatedAt()).isAfter(find(id).createdAt());
        });
    }

    @Test
    void unJalonNeSeModifiePlusApresLaCloture() {
        rollback(() -> {
            Project project = projectAt(ProjectStatus.EN_COURS);
            Milestone milestone = application
                    .getBean(MilestoneRepository.class)
                    .findByProjectIdOrderByDueDateAscTitleAsc(project.id())
                    .getFirst();
            MilestoneContent later = new MilestoneContent("Maquette", null, LocalDate.of(2027, 3, 1));
            milestone.edit(later);
            assertThat(milestone.dueDate()).isEqualTo(later.dueDate());
            engine.change(project, ProjectStatus.TERMINE, null, RESPONSABLE);
            assertRefused(() -> milestone.edit(later), HttpStatus.CONFLICT, null);
        });
    }

    // --- Transactions ---

    /** Demander un complément et refuser le même sujet au même moment : une seule décision passe, l'autre est refusée. */
    @Test
    void deuxDecisionsEnMemeTemps() throws Exception {
        try (ExecutorService threads = Executors.newFixedThreadPool(2)) {
            for (int round = 0; round < 10; round++) {
                UUID id = commit((subject) -> {});
                CountDownLatch bothLoaded = new CountDownLatch(2);
                List<Future<Boolean>> results = new ArrayList<>();
                for (SubjectStatus to : List.of(SubjectStatus.COMPLEMENT_DEMANDE, SubjectStatus.REFUSE)) {
                    results.add(threads.submit(() -> passes(() -> transaction.executeWithoutResult((status) -> {
                        Subject subject = find(id); // les deux ont lu « déposé »
                        await(bothLoaded);
                        engine.change(subject, to, "Motif", RESPONSABLE);
                    }))));
                }
                assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(true, false);
                transaction.executeWithoutResult(
                        (status) -> assertThat(history(find(id))).hasSize(2));
            }
        }
    }

    @Test
    void sansTransactionLeMoteurRefuse() {
        assertThatThrownBy(() -> engine.deposit(content("Titre"), PORTEUR.id(), "DIGITAL", PORTEUR))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    // --- Outils ---

    private static Subject subjectAt(SubjectStatus status) {
        Subject subject = engine.deposit(content("Titre"), PORTEUR.id(), "DIGITAL", PORTEUR);
        switch (status) {
            case DEPOSE -> {}
            case ORIENTE -> {
                move(subject, SubjectStatus.PREQUALIFIE, RESPONSABLE);
                move(subject, SubjectStatus.ORIENTE, RESPONSABLE);
            }
            default -> move(subject, status, RESPONSABLE);
        }
        return subject;
    }

    private static Project projectAt(ProjectStatus status) {
        Project project = engine.frame(subjectAt(SubjectStatus.ORIENTE), "Objectifs", PLAN, REFERENT_M2I);
        if (status == ProjectStatus.CADRE) {
            return project;
        }
        engine.change(project, ProjectStatus.EQUIPE_AFFECTEE, null, REFERENT_M2I);
        if (status == ProjectStatus.EQUIPE_AFFECTEE) {
            return project;
        }
        engine.change(project, ProjectStatus.EN_COURS, null, REFERENT_M2I);
        if (status == ProjectStatus.ABANDONNE) {
            engine.change(project, ProjectStatus.ABANDONNE, "Motif", RESPONSABLE);
        } else if (status != ProjectStatus.EN_COURS) {
            project.writeLessonsLearned("Retour d'expérience");
            engine.change(project, ProjectStatus.TERMINE, null, RESPONSABLE);
            if (status == ProjectStatus.CAPITALISE) {
                engine.change(project, ProjectStatus.CAPITALISE, null, RESPONSABLE);
            }
        }
        return project;
    }

    private static void move(Subject subject, SubjectStatus to, CurrentUser user) {
        if (to == SubjectStatus.ORIENTE) {
            engine.orient(subject, "M2I", "Motif", user);
        } else {
            engine.change(subject, to, "Motif", user);
        }
    }

    private static List<Decision> history(Subject subject) {
        return application.getBean(DecisionRepository.class).findBySubjectIdOrderByCreatedAt(subject.id());
    }

    private static Subject find(UUID id) {
        return application.getBean(SubjectRepository.class).findById(id).orElseThrow();
    }

    /** Un sujet déposé, puis modifié par le test, réellement enregistré. */
    private static UUID commit(Consumer<Subject> next) {
        return transaction.execute((status) -> {
            Subject subject = subjectAt(SubjectStatus.DEPOSE);
            next.accept(subject);
            return subject.id();
        });
    }

    /** Tout ce que fait le test est annulé à la fin. */
    private static void rollback(Runnable test) {
        transaction.executeWithoutResult((status) -> {
            status.setRollbackOnly();
            test.run();
        });
    }

    private static boolean passes(Runnable action) {
        try {
            action.run();
            return true;
        } catch (ApiException refused) {
            return false;
        }
    }

    private static void assertReasonRequired(Runnable action) {
        assertRefused(action, HttpStatus.BAD_REQUEST, "Champ reason : obligatoire pour cette décision.");
    }

    private static void assertRefused(Runnable action, HttpStatus status, String message) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(ApiException.class, (refusal) -> {
            assertThat(refusal.status()).isEqualTo(status);
            if (message != null) {
                assertThat(refusal).hasMessage(message);
            }
        });
    }

    private static void await(CountDownLatch latch) {
        latch.countDown();
        try {
            latch.await();
        } catch (InterruptedException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static SubjectContent content(String title) {
        return new SubjectContent(title, "Problème", "Valeur", "Livrable", null, null, null);
    }

    private static CurrentUser user(Role role) {
        return new CurrentUser(UUID.randomUUID(), Set.of(role));
    }
}
