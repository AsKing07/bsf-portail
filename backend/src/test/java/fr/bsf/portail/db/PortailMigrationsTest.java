package fr.bsf.portail.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bsf.portail.domain.DeliverableVersionStatus;
import fr.bsf.portail.domain.ProjectStatus;
import fr.bsf.portail.domain.SubjectStatus;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * BSF-53 — Les migrations du Portail, appliquées par Flyway sur un vrai PostgreSQL 18.
 *
 * <p>Ces tests prouvent ce que la <strong>base</strong> garantit seule, même si le code applicatif est contourné :
 * statuts, règles de gestion portées par des contraintes, historique immuable, droits du compte applicatif.
 * Les règles « serveur » (transitions, qui décide, maximums de 5) se testeront avec le code qui les porte.
 * Toutes les données sont fictives et générées.
 */
class PortailMigrationsTest {

    /** SQLSTATE PostgreSQL : la raison exacte d'un refus, pas seulement « une erreur ». */
    private static final String CHECK_VIOLATION = "23514";

    private static final String UNIQUE_VIOLATION = "23505";
    private static final String FOREIGN_KEY_VIOLATION = "23503";
    private static final String NOT_NULL_VIOLATION = "23502";
    private static final String RESTRICT_VIOLATION = "23001";
    private static final String INSUFFICIENT_PRIVILEGE = "42501";

    private static TestPostgres.Database db;

    @BeforeAll
    static void migrate() throws SQLException {
        db = TestPostgres.newDatabase();
        db.flyway().migrate();
    }

    @AfterAll
    static void dropDatabase() throws SQLException {
        if (db != null) {
            db.close();
        }
    }

    // ============================================================== schéma reconstruit depuis zéro

    @Test
    void uneBaseVideRecoitLesDouzeTablesDuModeleFige() throws SQLException {
        assertThat(queryStrings("""
                SELECT table_name FROM information_schema.tables
                 WHERE table_schema = 'public' AND table_name <> 'flyway_schema_history' ORDER BY table_name"""))
                .containsExactly(
                        "comment",
                        "decision",
                        "deliverable",
                        "deliverable_version",
                        "expected_skill",
                        "milestone",
                        "program",
                        "project",
                        "risk",
                        "subject",
                        "subject_suggested_apprentice",
                        "team_member");
        assertThat(db.flyway().info().current().getVersion()).isEqualTo(MigrationVersion.fromVersion("5"));
    }

    @Test
    void lesDeuxFormationsSontChargeesEtAucuneAutre() throws SQLException {
        assertThat(queryStrings("SELECT code FROM program ORDER BY code")).containsExactly("M2I", "MAALSI");
    }

    @Test
    void uneBaseMigreeEnUneFoisEstIdentiqueAUneBaseMigreePasAPas() throws SQLException {
        try (TestPostgres.Database stepByStep = TestPostgres.newDatabase()) {
            for (String version : List.of("1", "2", "3", "4", "5")) {
                stepByStep.flywayUpTo(version).migrate();
            }
            List<String> reference = SchemaFingerprint.of(db);
            assertThat(reference)
                    .as("empreinte non vide : la comparaison n'est pas vide de sens")
                    .hasSizeGreaterThan(150);
            assertThat(SchemaFingerprint.of(stepByStep)).isEqualTo(reference);
        }
    }

    @Test
    void uneMigrationDejaAppliqueeNeSeRejouePas() {
        assertThat(db.flyway().migrate().migrationsExecuted).isZero();
        assertThatCode(() -> db.flyway().validate()).doesNotThrowAnyException();
    }

    // ============================================================== les douze statuts, côté base

    @Nested
    class Statuts {

        @Test
        void lesEnumJavaEtLesContraintesDeLaBaseListentLesMemesCodes() throws SQLException {
            assertThat(checkValues("subject_status_check")).isEqualTo(names(SubjectStatus.values()));
            assertThat(checkValues("project_status_check")).isEqualTo(names(ProjectStatus.values()));
            assertThat(checkValues("deliverable_version_status_check"))
                    .isEqualTo(names(DeliverableVersionStatus.values()));
            assertThat(names(SubjectStatus.values()).size()
                            + names(ProjectStatus.values()).size())
                    .as("douze statuts métier, sujet et projet (D-025)")
                    .isEqualTo(12);
        }

        @ParameterizedTest
        @ValueSource(strings = {"INVALIDE", "depose", "EN_COURS", ""})
        void unStatutDeSujetInconnuEstRefuse(String status) {
            assertRejected(CHECK_VIOLATION, () -> exec("""
                    INSERT INTO subject (entity_code, title, problem, value, expected_deliverable, owner_id,
                                         sponsor_id, status)
                    VALUES ('DIGITAL', 'Sujet fictif', 'Problème', 'Valeur', 'Livrable', ?, ?, ?)""", UUID.randomUUID(), UUID.randomUUID(), status));
        }

        @ParameterizedTest
        @ValueSource(strings = {"INVALIDE", "DEPOSE", "VALIDE"})
        void unStatutDeProjetInconnuEstRefuse(String status) throws SQLException {
            UUID subject = orientedSubject("M2I");
            assertRejected(CHECK_VIOLATION, () -> exec("""
                    INSERT INTO project (subject_id, program_code, objectives, status)
                    VALUES (?, 'M2I', 'Objectifs', ?)""", subject, status));
        }

        @ParameterizedTest
        @ValueSource(strings = {"INVALIDE", "CADRE", "ORIENTE"})
        void unStatutDeVersionDeLivrableInconnuEstRefuse(String status) throws SQLException {
            UUID deliverable = deliverable(project("M2I"));
            assertRejected(CHECK_VIOLATION, () -> exec("""
                    INSERT INTO deliverable_version (deliverable_id, version_number, url, submitted_by, status)
                    VALUES (?, 1, 'https://exemple.test/rendu', ?, ?)""", deliverable, UUID.randomUUID(), status));
        }

        @Test
        void unNouveauSujetEstDeposeEtUnNouveauProjetCadre() throws SQLException {
            UUID subject = subject();
            assertThat(queryString("SELECT status FROM subject WHERE id = ?", subject))
                    .isEqualTo("DEPOSE");
            UUID project = project("MAALSI");
            assertThat(queryString("SELECT status FROM project WHERE id = ?", project))
                    .isEqualTo("CADRE");
        }
    }

    // ============================================================== règles de gestion portées par la base

    @Nested
    class Sujet {

        @Test
        void rg02UnSujetOrienteSansFormationEstRefuse() {
            assertRejected(CHECK_VIOLATION, () -> exec("""
                    INSERT INTO subject (entity_code, title, problem, value, expected_deliverable, owner_id,
                                         sponsor_id, status)
                    VALUES ('DIGITAL', 'Sujet', 'Problème', 'Valeur', 'Livrable', ?, ?, 'ORIENTE')""", UUID.randomUUID(), UUID.randomUUID()));
        }

        @Test
        void rg02UneFormationPoseeHorsOrientationEstRefusee() {
            assertRejected(CHECK_VIOLATION, () -> exec("""
                    INSERT INTO subject (entity_code, title, problem, value, expected_deliverable, owner_id,
                                         sponsor_id, program_code)
                    VALUES ('DIGITAL', 'Sujet', 'Problème', 'Valeur', 'Livrable', ?, ?, 'M2I')""", UUID.randomUUID(), UUID.randomUUID()));
        }

        @Test
        void uneFormationInconnueEstRefusee() {
            assertRejected(FOREIGN_KEY_VIOLATION, () -> exec("""
                    INSERT INTO subject (entity_code, title, problem, value, expected_deliverable, owner_id, sponsor_id,
                                         status, program_code)
                    VALUES ('DIGITAL', 'Sujet', 'Problème', 'Valeur', 'Livrable', ?, ?, 'ORIENTE', 'MBA')""", UUID.randomUUID(), UUID.randomUUID()));
        }

        @Test
        void unChampObligatoireNeSeRemplitPasDEspaces() {
            assertRejected(CHECK_VIOLATION, () -> exec("""
                    INSERT INTO subject (entity_code, title, problem, value, expected_deliverable, owner_id, sponsor_id)
                    VALUES ('DIGITAL', '   ', 'Problème', 'Valeur', 'Livrable', ?, ?)""", UUID.randomUUID(), UUID.randomUUID()));
        }

        @ParameterizedTest
        @ValueSource(
                strings = {
                    "http://exemple.test/cdc",
                    "javascript:alert(1)",
                    "ftp://exemple.test/cdc",
                    "HTTPS://exemple.test/cdc"
                })
        void rg24LeLienDuCahierDesChargesNAccepteQueHttps(String url) {
            assertRejected(CHECK_VIOLATION, () -> exec("""
                    INSERT INTO subject (entity_code, title, problem, value, expected_deliverable, owner_id, sponsor_id,
                                         specification_url)
                    VALUES ('DIGITAL', 'Sujet', 'Problème', 'Valeur', 'Livrable', ?, ?, ?)""", UUID.randomUUID(), UUID.randomUUID(), url));
        }

        @Test
        void rg24LeLienDuCahierDesChargesEstFacultatifEtAccepteHttps() {
            assertThatCode(() -> exec("""
                    INSERT INTO subject (entity_code, title, problem, value, expected_deliverable, owner_id, sponsor_id,
                                         specification_url)
                    VALUES ('DIGITAL', 'Sujet', 'Problème', 'Valeur', 'Livrable', ?, ?, 'https://exemple.test/cdc')""", UUID.randomUUID(), UUID.randomUUID()))
                    .doesNotThrowAnyException();
        }

        @Test
        void d100UnSujetPorteToujoursSonEntite() {
            assertRejected(NOT_NULL_VIOLATION, () -> exec("""
                    INSERT INTO subject (title, problem, value, expected_deliverable, owner_id, sponsor_id)
                    VALUES ('Sujet', 'Problème', 'Valeur', 'Livrable', ?, ?)""", UUID.randomUUID(), UUID.randomUUID()));
        }

        @ParameterizedTest
        @ValueSource(strings = {"digital", "Direction du digital", "1DIGITAL", "RELATION-CLIENT", ""})
        void d100UneEntiteSeDesigneParSonCodeJamaisParSonLibelle(String value) {
            assertRejected(CHECK_VIOLATION, () -> exec("""
                    INSERT INTO subject (entity_code, title, problem, value, expected_deliverable, owner_id, sponsor_id)
                    VALUES (?, 'Sujet', 'Problème', 'Valeur', 'Livrable', ?, ?)""", value, UUID.randomUUID(), UUID.randomUUID()));
        }

        @Test
        void updatedAtSuitChaqueModification() throws SQLException {
            UUID subject = subject();
            exec("UPDATE subject SET updated_at = now() - interval '1 day' WHERE id = ?", subject);
            exec("UPDATE subject SET title = 'Titre corrigé' WHERE id = ?", subject);
            Timestamp updated = queryTimestamp("SELECT updated_at FROM subject WHERE id = ?", subject);
            assertThat(updated.toInstant()).isAfter(Instant.now().minus(1, ChronoUnit.HOURS));
        }
    }

    @Nested
    class Projet {

        @Test
        void rg01UnSujetNeDonneQuUnProjet() throws SQLException {
            UUID subject = orientedSubject("M2I");
            exec("INSERT INTO project (subject_id, program_code, objectives) VALUES (?, 'M2I', 'Objectifs')", subject);
            assertRejected(
                    UNIQUE_VIOLATION,
                    () -> exec(
                            "INSERT INTO project (subject_id, program_code, objectives) VALUES (?, 'M2I', 'Autres')",
                            subject));
        }

        @Test
        void rg03LaFormationDuProjetEstCelleDeLOrientation() throws SQLException {
            UUID subject = orientedSubject("M2I");
            assertRejected(
                    FOREIGN_KEY_VIOLATION,
                    () -> exec(
                            "INSERT INTO project (subject_id, program_code, objectives) VALUES (?, 'MAALSI', 'Objectifs')",
                            subject));
        }

        @Test
        void rg03UnSujetNonOrienteNeDevientPasProjet() throws SQLException {
            UUID subject = subject();
            assertRejected(
                    FOREIGN_KEY_VIOLATION,
                    () -> exec(
                            "INSERT INTO project (subject_id, program_code, objectives) VALUES (?, 'M2I', 'Objectifs')",
                            subject));
        }

        @Test
        void rg18PasDeCapitalisationSansRetourDExperience() throws SQLException {
            UUID project = project("M2I");
            assertRejected(
                    CHECK_VIOLATION, () -> exec("UPDATE project SET status = 'CAPITALISE' WHERE id = ?", project));
            assertRejected(
                    CHECK_VIOLATION,
                    () -> exec(
                            "UPDATE project SET status = 'CAPITALISE', lessons_learned = '  ' WHERE id = ?", project));
            assertThatCode(() -> exec(
                            "UPDATE project SET status = 'CAPITALISE', lessons_learned = 'Ce que nous avons appris' WHERE id = ?",
                            project))
                    .doesNotThrowAnyException();
        }
    }

    @Nested
    class Equipe {

        @Test
        void rg06UnAlternantNAQuUneAffectationActive() throws SQLException {
            UUID alternant = UUID.randomUUID();
            assign(project("M2I"), alternant);
            UUID other = project("M2I");
            assertRejected(UNIQUE_VIOLATION, () -> assign(other, alternant));
        }

        @Test
        void rg06UnAlternantRetirePeutEtreAffecteAilleursEtRevenir() throws SQLException {
            UUID alternant = UUID.randomUUID();
            UUID first = project("M2I");
            UUID membership = assign(first, alternant);
            exec("""
                    UPDATE team_member SET removed_at = now(), removed_by = ?, removal_reason = 'Clôture du projet'
                     WHERE id = ?""", UUID.randomUUID(), membership);
            assertThatCode(() -> assign(project("M2I"), alternant)).doesNotThrowAnyException();
        }

        @Test
        void unRetraitPorteToujoursSonAuteurEtSonMotif() throws SQLException {
            UUID membership = assign(project("M2I"), UUID.randomUUID());
            assertRejected(
                    CHECK_VIOLATION, () -> exec("UPDATE team_member SET removed_at = now() WHERE id = ?", membership));
            assertRejected(
                    CHECK_VIOLATION,
                    () -> exec(
                            "UPDATE team_member SET removed_at = assigned_at - interval '1 day', removed_by = ?,"
                                    + " removal_reason = 'Motif' WHERE id = ?",
                            UUID.randomUUID(),
                            membership));
        }
    }

    @Nested
    class Competences {

        @ParameterizedTest
        @ValueSource(strings = {"SPRING_BOOT", "ANGULAR", "POSTGRESQL_18"})
        void rg16UneCompetenceSAssocieParSonCode(String code) throws SQLException {
            UUID project = project("M2I");
            assertThatCode(() -> exec(
                            "INSERT INTO expected_skill (project_id, skill_code, created_by) VALUES (?, ?, ?)",
                            project,
                            code,
                            UUID.randomUUID()))
                    .doesNotThrowAnyException();
        }

        @ParameterizedTest
        @ValueSource(strings = {"spring_boot", "Spring Boot", "Développer une API REST", "SPRING-BOOT", ""})
        void rg16UnLibelleOuUnCodeNonNormaliseEstRefuse(String value) throws SQLException {
            UUID project = project("M2I");
            assertRejected(
                    CHECK_VIOLATION,
                    () -> exec(
                            "INSERT INTO expected_skill (project_id, skill_code, created_by) VALUES (?, ?, ?)",
                            project,
                            value,
                            UUID.randomUUID()));
        }

        @Test
        void rg16UneCompetenceNeSAssocieQuUneFoisParProjet() throws SQLException {
            UUID project = project("M2I");
            exec(
                    "INSERT INTO expected_skill (project_id, skill_code, created_by) VALUES (?, 'JAVA', ?)",
                    project,
                    UUID.randomUUID());
            assertRejected(
                    UNIQUE_VIOLATION,
                    () -> exec(
                            "INSERT INTO expected_skill (project_id, skill_code, created_by) VALUES (?, 'JAVA', ?)",
                            project,
                            UUID.randomUUID()));
        }

        @Test
        void aucuneColonneNePeutPorterUnLibelleDeCompetence() throws SQLException {
            assertThat(queryStrings("""
                    SELECT column_name FROM information_schema.columns
                     WHERE table_name = 'expected_skill' ORDER BY ordinal_position"""))
                    .containsExactly("project_id", "skill_code", "proof_details", "created_by", "created_at");
        }
    }

    @Nested
    class Livrables {

        @Test
        void rg13LeJalonDuLivrableEstDuMemeProjet() throws SQLException {
            UUID project = project("M2I");
            UUID milestoneOfAnotherProject = milestone(project("M2I"));
            assertRejected(
                    FOREIGN_KEY_VIOLATION,
                    () -> exec(
                            "INSERT INTO deliverable (project_id, milestone_id, title, created_by) VALUES (?, ?, 'Rendu', ?)",
                            project,
                            milestoneOfAnotherProject,
                            UUID.randomUUID()));
        }

        @ParameterizedTest
        @ValueSource(strings = {"javascript:alert(1)", "data:text/html,x", "file:///etc/passwd", "exemple.test/rendu"})
        void laReferenceDUneVersionNAccepteQueHttpEtHttps(String url) throws SQLException {
            UUID deliverable = deliverable(project("M2I"));
            assertRejected(CHECK_VIOLATION, () -> exec("""
                    INSERT INTO deliverable_version (deliverable_id, version_number, url, submitted_by)
                    VALUES (?, 1, ?, ?)""", deliverable, url, UUID.randomUUID()));
        }

        @Test
        void unNumeroDeVersionEstUniqueEtCommenceAUn() throws SQLException {
            UUID deliverable = deliverable(project("M2I"));
            version(deliverable, 1);
            assertRejected(UNIQUE_VIOLATION, () -> version(deliverable, 1));
            assertRejected(CHECK_VIOLATION, () -> version(deliverable, 0));
        }
    }

    // ============================================================== l'historique des décisions

    @Nested
    class Decisions {

        @Test
        void rg14UneDecisionNeSeModifiePasMemePourLeProprietaireDeLaBase() throws SQLException {
            UUID decision = decision(subject(), "DEPOSE", null);
            assertRejected(
                    RESTRICT_VIOLATION, () -> exec("UPDATE decision SET reason = 'réécrit' WHERE id = ?", decision));
            assertRejected(RESTRICT_VIOLATION, () -> exec("DELETE FROM decision WHERE id = ?", decision));
            assertRejected(RESTRICT_VIOLATION, () -> exec("TRUNCATE decision CASCADE"));
            assertThat(queryString("SELECT status_after FROM decision WHERE id = ?", decision))
                    .isEqualTo("DEPOSE");
        }

        @Test
        void uneDecisionPorteExactementUnObjet() throws SQLException {
            UUID subject = subject();
            UUID project = project("M2I");
            assertRejected(
                    CHECK_VIOLATION,
                    () -> exec(
                            "INSERT INTO decision (status_after, author_id) VALUES ('DEPOSE', ?)", UUID.randomUUID()));
            assertRejected(
                    CHECK_VIOLATION,
                    () -> exec(
                            "INSERT INTO decision (subject_id, project_id, status_after, author_id) VALUES (?, ?, 'DEPOSE', ?)",
                            subject,
                            project,
                            UUID.randomUUID()));
        }

        @Test
        void unSujetNePrendPasUnStatutDeProjet() throws SQLException {
            UUID subject = subject();
            assertRejected(
                    CHECK_VIOLATION,
                    () -> exec(
                            "INSERT INTO decision (subject_id, status_before, status_after, author_id)"
                                    + " VALUES (?, 'DEPOSE', 'EN_COURS', ?)",
                            subject,
                            UUID.randomUUID()));
            UUID project = project("M2I");
            assertRejected(
                    CHECK_VIOLATION,
                    () -> exec(
                            "INSERT INTO decision (project_id, status_before, status_after, author_id)"
                                    + " VALUES (?, 'DEPOSE', 'CADRE', ?)",
                            project,
                            UUID.randomUUID()));
        }

        @ParameterizedTest
        @ValueSource(strings = {"COMPLEMENT_DEMANDE", "REFUSE", "AJOURNE", "ORIENTE"})
        void rg15UneDecisionSurUnSujetExigeUnMotif(String status) throws SQLException {
            UUID subject = subject();
            assertRejected(CHECK_VIOLATION, () -> decision(subject, status, null));
            assertRejected(CHECK_VIOLATION, () -> decision(subject, status, "   "));
            assertThatCode(() -> decision(subject, status, "Motif écrit")).doesNotThrowAnyException();
        }

        @Test
        void rg15AbandonnerUnProjetOuRefuserUnLivrableExigeUnMotif() throws SQLException {
            UUID project = project("M2I");
            assertRejected(
                    CHECK_VIOLATION,
                    () -> exec(
                            "INSERT INTO decision (project_id, status_before, status_after, author_id)"
                                    + " VALUES (?, 'EN_COURS', 'ABANDONNE', ?)",
                            project,
                            UUID.randomUUID()));
            UUID version = version(deliverable(project), 1);
            assertRejected(
                    CHECK_VIOLATION,
                    () -> exec(
                            "INSERT INTO decision (deliverable_version_id, status_before, status_after, author_id)"
                                    + " VALUES (?, 'DEPOSE', 'REFUSE', ?)",
                            version,
                            UUID.randomUUID()));
        }

        @Test
        void unePrequalificationNExigePasDeMotif() throws SQLException {
            assertThatCode(() -> decision(subject(), "PREQUALIFIE", null)).doesNotThrowAnyException();
        }

        @Test
        void unCommentaireNeSeModifieNiNeSeSupprime() throws SQLException {
            UUID subject = subject();
            UUID comment = queryUuid(
                    "INSERT INTO comment (subject_id, author_id, content) VALUES (?, ?, 'Avis fictif') RETURNING id",
                    subject,
                    UUID.randomUUID());
            assertRejected(RESTRICT_VIOLATION, () -> exec("UPDATE comment SET content = 'x' WHERE id = ?", comment));
            assertRejected(RESTRICT_VIOLATION, () -> exec("DELETE FROM comment WHERE id = ?", comment));
            assertRejected(
                    CHECK_VIOLATION,
                    () -> exec("INSERT INTO comment (author_id, content) VALUES (?, 'Sans objet')", UUID.randomUUID()));
        }
    }

    @Nested
    class Risques {

        @Test
        void unRisqueSeCoteMaisUnBlocageNon() throws SQLException {
            UUID project = project("M2I");
            assertRejected(
                    CHECK_VIOLATION,
                    () -> exec(
                            "INSERT INTO risk (project_id, label, created_by) VALUES (?, 'Risque non coté', ?)",
                            project,
                            UUID.randomUUID()));
            assertThatCode(() -> exec(
                            "INSERT INTO risk (project_id, kind, label, created_by) VALUES (?, 'BLOCAGE', 'Blocage', ?)",
                            project,
                            UUID.randomUUID()))
                    .doesNotThrowAnyException();
            assertRejected(
                    CHECK_VIOLATION,
                    () -> exec(
                            "INSERT INTO risk (project_id, label, probability, impact, created_by) VALUES (?, 'Risque', 4, 1, ?)",
                            project,
                            UUID.randomUUID()));
        }

        @Test
        void unRisqueClosPorteSaDateDeCloture() throws SQLException {
            UUID risk = queryUuid("""
                    INSERT INTO risk (project_id, label, probability, impact, created_by)
                    VALUES (?, 'Risque', 2, 3, ?) RETURNING id""", project("M2I"), UUID.randomUUID());
            assertRejected(CHECK_VIOLATION, () -> exec("UPDATE risk SET state = 'CLOS' WHERE id = ?", risk));
            assertThatCode(() -> exec("UPDATE risk SET state = 'CLOS', closed_at = now() WHERE id = ?", risk))
                    .doesNotThrowAnyException();
        }
    }

    // ============================================================== droits du compte applicatif (RG-19)

    @Nested
    class CompteApplicatif {

        @Test
        void lApplicationLitInsereEtMetAJour() throws SQLException {
            try (Connection app = db.asApplication()) {
                UUID subject = queryUuid(app, """
                        INSERT INTO subject (entity_code, title, problem, value, expected_deliverable,
                                             owner_id, sponsor_id)
                        VALUES ('DIGITAL', 'Sujet', 'Problème', 'Valeur', 'Livrable', ?, ?) RETURNING id""", UUID.randomUUID(), UUID.randomUUID());
                exec(app, "UPDATE subject SET title = 'Titre' WHERE id = ?", subject);
                exec(
                        app,
                        "INSERT INTO decision (subject_id, status_after, author_id) VALUES (?, 'DEPOSE', ?)",
                        subject,
                        UUID.randomUUID());
                assertThat(queryStrings(app, "SELECT code FROM program ORDER BY code"))
                        .hasSize(2);
            }
        }

        @Test
        void lApplicationNeSupprimeRien() throws SQLException {
            UUID subject = subject();
            try (Connection app = db.asApplication()) {
                for (String table : List.of(
                        "subject",
                        "project",
                        "team_member",
                        "deliverable",
                        "deliverable_version",
                        "decision",
                        "comment",
                        "risk",
                        "milestone",
                        "expected_skill",
                        "subject_suggested_apprentice",
                        "program")) {
                    assertRejected(INSUFFICIENT_PRIVILEGE, () -> exec(app, "DELETE FROM " + table));
                }
                assertRejected(INSUFFICIENT_PRIVILEGE, () -> exec(app, "TRUNCATE subject CASCADE"));
            }
            assertThat(queryString("SELECT status FROM subject WHERE id = ?", subject))
                    .isEqualTo("DEPOSE");
        }

        @Test
        void lApplicationNeModifieNiLHistoriqueNiLesFormationsNiLeSchema() throws SQLException {
            try (Connection app = db.asApplication()) {
                assertRejected(INSUFFICIENT_PRIVILEGE, () -> exec(app, "UPDATE decision SET reason = 'x'"));
                assertRejected(INSUFFICIENT_PRIVILEGE, () -> exec(app, "UPDATE comment SET content = 'x'"));
                assertRejected(INSUFFICIENT_PRIVILEGE, () -> exec(app, "UPDATE program SET active = false"));
                assertRejected(
                        INSUFFICIENT_PRIVILEGE,
                        () -> exec(app, "INSERT INTO program (code, label) VALUES ('MBA', 'MBA')"));
                assertRejected(INSUFFICIENT_PRIVILEGE, () -> exec(app, "CREATE TABLE intrusion (id int)"));
                assertRejected(INSUFFICIENT_PRIVILEGE, () -> exec(app, "ALTER TABLE subject DROP COLUMN title"));
                assertRejected(INSUFFICIENT_PRIVILEGE, () -> exec(app, "SELECT * FROM flyway_schema_history"));
            }
        }

        @Test
        void unChampObligatoireAbsentEstRefuseAussiPourLApplication() throws SQLException {
            try (Connection app = db.asApplication()) {
                assertRejected(NOT_NULL_VIOLATION, () -> exec(app, """
                        INSERT INTO subject (entity_code, title, problem, value, expected_deliverable, owner_id)
                        VALUES ('DIGITAL', 'Sujet', 'Problème', 'Valeur', 'Livrable', ?)""", UUID.randomUUID()));
            }
        }
    }

    // ============================================================== jeux de données fictifs

    private static UUID subject() throws SQLException {
        return queryUuid("""
                INSERT INTO subject (entity_code, title, problem, value, expected_deliverable, owner_id, sponsor_id)
                VALUES ('DIGITAL', 'Sujet fictif', 'Problème fictif', 'Valeur fictive', 'Livrable fictif', ?, ?)
                RETURNING id""", UUID.randomUUID(), UUID.randomUUID());
    }

    private static UUID orientedSubject(String program) throws SQLException {
        return queryUuid("""
                INSERT INTO subject (entity_code, title, problem, value, expected_deliverable, owner_id, sponsor_id,
                                     status, program_code)
                VALUES ('DIGITAL', 'Sujet fictif', 'Problème fictif', 'Valeur fictive', 'Livrable fictif', ?, ?,
                        'ORIENTE', ?)
                RETURNING id""", UUID.randomUUID(), UUID.randomUUID(), program);
    }

    private static UUID project(String program) throws SQLException {
        return queryUuid("""
                INSERT INTO project (subject_id, program_code, objectives) VALUES (?, ?, 'Objectifs fictifs')
                RETURNING id""", orientedSubject(program), program);
    }

    private static UUID milestone(UUID project) throws SQLException {
        return queryUuid("""
                INSERT INTO milestone (project_id, title, due_date) VALUES (?, ?, ?) RETURNING id""", project, "Jalon " + UUID.randomUUID(), LocalDate.of(2027, 2, 4));
    }

    private static UUID deliverable(UUID project) throws SQLException {
        return queryUuid("""
                INSERT INTO deliverable (project_id, milestone_id, title, created_by) VALUES (?, ?, 'Rendu', ?)
                RETURNING id""", project, milestone(project), UUID.randomUUID());
    }

    private static UUID version(UUID deliverable, int number) throws SQLException {
        return queryUuid("""
                INSERT INTO deliverable_version (deliverable_id, version_number, url, submitted_by)
                VALUES (?, ?, 'https://exemple.test/rendu', ?) RETURNING id""", deliverable, number, UUID.randomUUID());
    }

    private static UUID assign(UUID project, UUID alternant) throws SQLException {
        return queryUuid("""
                INSERT INTO team_member (project_id, user_id, project_role, assigned_by, reason)
                VALUES (?, ?, 'Développeur', ?, 'Affectation fictive') RETURNING id""", project, alternant, UUID.randomUUID());
    }

    private static UUID decision(UUID subject, String statusAfter, String reason) throws SQLException {
        return queryUuid("""
                INSERT INTO decision (subject_id, status_after, reason, author_id) VALUES (?, ?, ?, ?)
                RETURNING id""", subject, statusAfter, reason, UUID.randomUUID());
    }

    // ============================================================== outils JDBC

    @FunctionalInterface
    interface SqlAction {
        void run() throws SQLException;
    }

    private static void assertRejected(String sqlState, SqlAction action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(SQLException.class)
                .satisfies((ex) -> assertThat(((SQLException) ex).getSQLState())
                        .as("SQLSTATE attendu %s, message : %s", sqlState, ex.getMessage())
                        .isEqualTo(sqlState));
    }

    /** Valeurs autorisées par une contrainte CHECK, lues dans le catalogue de PostgreSQL. */
    private static Set<String> checkValues(String constraint) throws SQLException {
        String definition =
                queryString("SELECT pg_get_constraintdef(oid) FROM pg_constraint WHERE conname = ?", constraint);
        assertThat(definition).as("contrainte %s", constraint).isNotNull();
        Set<String> values = new LinkedHashSet<>();
        Matcher matcher = Pattern.compile("'([^']*)'").matcher(definition);
        while (matcher.find()) {
            values.add(matcher.group(1));
        }
        return values;
    }

    private static Set<String> names(Enum<?>[] constants) {
        Set<String> names = new LinkedHashSet<>();
        Arrays.stream(constants).map(Enum::name).forEach(names::add);
        return names;
    }

    private static void exec(String sql, Object... params) throws SQLException {
        try (Connection owner = db.asOwner()) {
            exec(owner, sql, params);
        }
    }

    private static void exec(Connection connection, String sql, Object... params) throws SQLException {
        try (PreparedStatement statement = prepare(connection, sql, params)) {
            statement.execute();
        }
    }

    private static UUID queryUuid(String sql, Object... params) throws SQLException {
        try (Connection owner = db.asOwner()) {
            return queryUuid(owner, sql, params);
        }
    }

    private static UUID queryUuid(Connection connection, String sql, Object... params) throws SQLException {
        try (PreparedStatement statement = prepare(connection, sql, params);
                ResultSet rows = statement.executeQuery()) {
            rows.next();
            return rows.getObject(1, UUID.class);
        }
    }

    private static String queryString(String sql, Object... params) throws SQLException {
        try (Connection owner = db.asOwner();
                PreparedStatement statement = prepare(owner, sql, params);
                ResultSet rows = statement.executeQuery()) {
            return rows.next() ? rows.getString(1) : null;
        }
    }

    private static Timestamp queryTimestamp(String sql, Object... params) throws SQLException {
        try (Connection owner = db.asOwner();
                PreparedStatement statement = prepare(owner, sql, params);
                ResultSet rows = statement.executeQuery()) {
            rows.next();
            return rows.getTimestamp(1);
        }
    }

    private static List<String> queryStrings(String sql) throws SQLException {
        try (Connection owner = db.asOwner()) {
            return queryStrings(owner, sql);
        }
    }

    private static List<String> queryStrings(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet rows = statement.executeQuery()) {
            List<String> values = new ArrayList<>();
            while (rows.next()) {
                values.add(rows.getString(1));
            }
            return values;
        }
    }

    private static PreparedStatement prepare(Connection connection, String sql, Object... params) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            statement.setObject(i + 1, params[i]);
        }
        return statement;
    }
}
