package fr.bsf.portail.demo;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bsf.portail.PortailApplication;
import fr.bsf.portail.db.TestPostgres;
import fr.bsf.portail.directory.UserDirectory;
import fr.bsf.portail.domain.ProjectStatus;
import fr.bsf.portail.domain.SubjectStatus;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

/** BSF-102 — Les données fictives : sur demande, une seule fois, et cohérentes. */
class DemoDataTest {

    @Test
    void rienSansLaVariable() throws Exception {
        try (TestPostgres.Database database = TestPostgres.newDatabase()) {
            start(database).close();
            start(database, "--BSF_DEMO_DATA=").close();
            start(database, "--BSF_DEMO_DATA=false").close();
            assertThat(read(database, "SELECT count(*)::text FROM subject")).containsExactly("0");
        }
    }

    @Test
    void chaqueStatutEstRepresenteUneSeuleFoisMalgreDeuxDemarrages() throws Exception {
        try (TestPostgres.Database database = TestPostgres.newDatabase()) {
            start(database, "--BSF_DEMO_DATA=true").close();
            List<String> before = read(database, "SELECT id::text FROM subject ORDER BY id");
            try (ConfigurableApplicationContext second = start(database, "--BSF_DEMO_DATA=true")) {
                assertThat(read(database, "SELECT id::text FROM subject ORDER BY id"))
                        .isEqualTo(before);
                everyoneHasAName(database, second.getBean(UserDirectory.class));
            }

            assertThat(read(database, "SELECT DISTINCT status FROM subject"))
                    .containsAll(names(SubjectStatus.values()));
            assertThat(read(database, "SELECT DISTINCT status FROM project"))
                    .containsAll(names(ProjectStatus.values()));
            assertThat(read(database, "SELECT DISTINCT program_code FROM project WHERE status = 'CADRE'"))
                    .containsExactlyInAnyOrder("M2I", "MAALSI");
            assertThat(read(database, """
                    SELECT title FROM subject s WHERE status = 'ORIENTE'
                       AND NOT EXISTS (SELECT 1 FROM project p WHERE p.subject_id = s.id)""")).as("sujets prêts à être cadrés").hasSize(2);
            assertThat(read(database, """
                    SELECT s.title FROM subject s WHERE status <>
                       (SELECT status_after FROM decision d WHERE d.subject_id = s.id ORDER BY created_at DESC LIMIT 1)
                    UNION ALL
                    SELECT p.id::text FROM project p WHERE status <>
                       (SELECT status_after FROM decision d WHERE d.project_id = p.id ORDER BY created_at DESC LIMIT 1)"""))
                    .as("statut différent de la dernière décision")
                    .isEmpty();
            assertThat(read(database, "SELECT id::text FROM decision WHERE created_at > now()"))
                    .as("décisions dans le futur")
                    .isEmpty();
        }
    }

    private static void everyoneHasAName(TestPostgres.Database database, UserDirectory directory) throws Exception {
        List<UUID> ids = read(database, """
                        SELECT owner_id::text FROM subject UNION SELECT sponsor_id::text FROM subject
                        UNION SELECT author_id::text FROM decision UNION SELECT user_id::text FROM team_member""").stream().map(UUID::fromString).toList();
        assertThat(directory.names(ids).values()).hasSizeGreaterThan(5).doesNotContain(UserDirectory.UNKNOWN);
    }

    private static ConfigurableApplicationContext start(TestPostgres.Database database, String... arguments) {
        String[] all = Stream.concat(Stream.of("--AUTH_ISSUER_URL=http://auth.exemple.test"), Stream.of(arguments))
                .toArray(String[]::new);
        return SpringApplication.run(PortailApplication.class, database.applicationArguments(all));
    }

    private static List<String> read(TestPostgres.Database database, String query) throws Exception {
        try (Connection owner = database.asOwner();
                Statement sql = owner.createStatement();
                ResultSet rows = sql.executeQuery(query)) {
            List<String> values = new ArrayList<>();
            while (rows.next()) {
                values.add(rows.getString(1));
            }
            return values;
        }
    }

    private static List<String> names(Enum<?>[] values) {
        return Stream.of(values).map(Enum::name).toList();
    }
}
