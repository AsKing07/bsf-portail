package fr.bsf.portail.swagger;

import static org.assertj.core.api.Assertions.assertThat;

import fr.bsf.portail.PortailApplication;
import fr.bsf.portail.db.TestPostgres;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** BSF-104 — La page Swagger : là quand on la demande, absente sinon, et sans effet sur la sécurité de l'API. */
class SwaggerTest {

    private static final HttpClient HTTP =
            HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();

    private static TestPostgres.Database database;

    @BeforeAll
    static void createDatabase() throws Exception {
        database = TestPostgres.newDatabase();
    }

    @AfterAll
    static void dropDatabase() throws Exception {
        database.close();
    }

    @Test
    void activeeElleSOuvreSansJetonMaisLApiResteFermee() throws Exception {
        try (ConfigurableApplicationContext application = start("true")) {
            HttpResponse<String> page = get(application, "/");
            assertThat(page.statusCode()).isEqualTo(200);
            assertThat(page.uri().getPath()).startsWith("/swagger-ui/");
            assertThat(page.body()).contains("Swagger UI");

            JsonNode api =
                    new JsonMapper().readTree(get(application, "/v3/api-docs").body());
            JsonNode programs = api.at("/paths/~1api~1v1~1programs/get");
            assertThat(programs.get("summary").asString()).isEqualTo("Lister les formations");
            assertThat(programs.get("description").asString()).contains("isAuthenticated()");
            assertThat(programs.get("responses").propertyNames()).contains("200", "401", "403");
            assertThat(api.at("/components/schemas/ApiError/properties").propertyNames())
                    .contains("code", "message", "fields");
            assertThat(api.get("paths").propertyNames()).allMatch((path) -> path.startsWith("/api/v1/"));
            assertThat(api.at("/paths/~1api~1v1~1tests~1me/get").has("parameters"))
                    .as("l'utilisateur courant vient du jeton, ce n'est pas un champ à remplir")
                    .isFalse();

            assertThat(get(application, "/api/v1/programs").statusCode()).isEqualTo(401);
            assertThat(get(application, "/autre").statusCode()).isEqualTo(401);
        }
    }

    @Test
    void sansLaVariableElleNExistePas() throws Exception {
        for (String value : new String[] {"", "false"}) {
            try (ConfigurableApplicationContext application = start(value)) {
                for (String path : new String[] {"/", "/swagger-ui/index.html", "/v3/api-docs"}) {
                    assertThat(get(application, path).statusCode())
                            .as("BSF_SWAGGER=\"%s\" %s", value, path)
                            .isEqualTo(401);
                }
            }
        }
    }

    @Test
    void laBonneCommandeSelonLeSysteme() {
        String url = "http://localhost:9001/";
        assertThat(BrowserOpener.command("Windows 11", url)).first().isEqualTo("rundll32");
        assertThat(BrowserOpener.command("Mac OS X", url)).containsExactly("open", url);
        assertThat(BrowserOpener.command("Linux", url)).containsExactly("xdg-open", url);
    }

    private static ConfigurableApplicationContext start(String swagger) {
        return SpringApplication.run(
                PortailApplication.class,
                database.applicationArguments(
                        "--AUTH_ISSUER_URL=http://auth.exemple.test",
                        "--BSF_SWAGGER=" + swagger,
                        "--BSF_SWAGGER_OPEN_BROWSER=false"));
    }

    private static HttpResponse<String> get(ConfigurableApplicationContext application, String path) throws Exception {
        String port = application.getEnvironment().getProperty("local.server.port");
        return HTTP.send(
                HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
