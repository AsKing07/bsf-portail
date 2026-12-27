package fr.bsf.portail.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fr.bsf.portail.PortailApplication;
import fr.bsf.portail.db.TestPostgres;
import fr.bsf.portail.domain.StatusEngine;
import fr.bsf.portail.domain.SubjectContent;
import fr.bsf.portail.security.CurrentUser;
import fr.bsf.portail.security.Role;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** BSF-99 — L'application entière, appelée en HTTP avec de vrais jetons signés, sur un vrai PostgreSQL 18. */
class ApiTest {

    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final JsonMapper JSON = new JsonMapper();

    private static TestPostgres.Database database;
    private static TestTokens auth;
    private static ConfigurableApplicationContext application;

    @BeforeAll
    static void start() throws Exception {
        database = TestPostgres.newDatabase();
        auth = new TestTokens();
        application = SpringApplication.run(
                PortailApplication.class, database.applicationArguments("--AUTH_ISSUER_URL=" + auth.issuer()));
    }

    @AfterAll
    static void stop() throws Exception {
        if (application != null) {
            application.close();
        }
        auth.close();
        database.close();
    }

    // --- La route modèle ---

    @Test
    void laRouteModeleLitLesFormationsEnBase() throws Exception {
        HttpResponse<String> response = get("/api/v1/programs", auth.token("ALTERNANT"));
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(JSON.readTree(response.body())).isEqualTo(JSON.readTree("""
                [{"code": "M2I", "label": "M2I Lead Developer", "active": true},
                 {"code": "MAALSI", "label": "MAALSI", "active": true}]"""));
    }

    @Test
    void laRouteModeleSuitLaBase() throws Exception {
        renameProgram("MAALSI", "Libellé modifié");
        try {
            assertThat(get("/api/v1/programs", auth.token("ALTERNANT")).body()).contains("Libellé modifié");
        } finally {
            renameProgram("MAALSI", "MAALSI");
        }
    }

    // --- Qui appelle ? 401 ---

    @Test
    void sansJeton() throws Exception {
        HttpResponse<String> response = get("/api/v1/programs", null);
        assertError(response, 401, "NON_AUTHENTIFIE");
        assertThat(response.headers().firstValue("WWW-Authenticate")).hasValue("Bearer");
    }

    @Test
    void jetonExpire() throws Exception {
        // Deux minutes : Spring tolère une minute d'écart entre deux horloges.
        Date past = Date.from(Instant.now().minusSeconds(120));
        assertInvalidToken(auth.token((claims) -> claims.expirationTime(past)));
    }

    @Test
    void jetonSigneParUneAutreCle() throws Exception {
        assertInvalidToken(auth.signedByUnknownKey());
    }

    @Test
    void jetonDUnAutreEmetteur() throws Exception {
        assertInvalidToken(auth.token((claims) -> claims.issuer("http://ailleurs.exemple.test")));
    }

    @Test
    void jetonDontLeSujetNestPasUnUuid() throws Exception {
        assertInvalidToken(auth.token((claims) -> claims.subject("alice")));
    }

    @Test
    void idTokenRefuse() throws Exception {
        assertInvalidToken(auth.token((claims) -> claims.claim("scope", null)));
    }

    @Test
    void jetonIllisible() throws Exception {
        assertInvalidToken("pas-un-jeton");
    }

    @Test
    void jetonObtenuParUnAutreProduitAccepte() throws Exception {
        String token = auth.token((claims) -> claims.audience("passeport-dev"));
        assertThat(get("/api/v1/programs", token).statusCode()).isEqualTo(200);
    }

    @Test
    void utilisateurCourantLuDansLeJeton() throws Exception {
        UUID id = UUID.randomUUID();
        String token = auth.token(
                (claims) -> claims.subject(id.toString()).claim("roles", List.of("PORTEUR", "ROLE_INCONNU")));
        JsonNode me = JSON.readTree(get("/api/v1/tests/me", token).body());
        assertThat(me).isEqualTo(JSON.readTree("{\"id\": \"" + id + "\", \"roles\": [\"PORTEUR\"]}"));
    }

    // --- A-t-il le droit ? 403 ---

    @Test
    void sansLeRoleDemande() throws Exception {
        assertError(get("/api/v1/tests/referent", auth.token("ALTERNANT", "PORTEUR")), 403, "ACCES_REFUSE");
    }

    @Test
    void avecLeRoleDemande() throws Exception {
        assertThat(get("/api/v1/tests/referent", auth.token("REFERENT_MAALSI")).statusCode())
                .isEqualTo(200);
    }

    @Test
    void horsDeLApiToutEstRefuse() throws Exception {
        assertError(get("/", null), 401, "NON_AUTHENTIFIE");
        assertError(get("/", auth.token("ADMINISTRATEUR")), 403, "ACCES_REFUSE");
        assertError(get("/error", auth.token("ADMINISTRATEUR")), 403, "ACCES_REFUSE");
    }

    /** Une route écrite sans dire qui peut l'appeler fait échouer ce test. */
    @Test
    void chaqueRouteDitQuiPeutLAppeler() {
        var routes = application
                .getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class)
                .getHandlerMethods();
        assertThat(routes).isNotEmpty();
        assertThat(routes).allSatisfy((route, method) -> {
            if (method.getBeanType() != FallbackErrorController.class) {
                assertThat(AnnotatedElementUtils.hasAnnotation(method.getMethod(), PreAuthorize.class)
                                || AnnotatedElementUtils.hasAnnotation(method.getBeanType(), PreAuthorize.class))
                        .as("@PreAuthorize manque sur %s (%s)", route, method)
                        .isTrue();
            }
        });
    }

    // --- Les autres erreurs ---

    @Test
    void routeInconnue() throws Exception {
        assertError(get("/api/v1/inconnue", null), 401, "NON_AUTHENTIFIE");
        assertError(get("/api/v1/inconnue", auth.token("ALTERNANT")), 404, "RESSOURCE_INTROUVABLE");
    }

    @Test
    void objetIntrouvable() throws Exception {
        JsonNode error = assertError(
                get("/api/v1/tests/objects/" + UUID.randomUUID(), auth.token("ALTERNANT")),
                404,
                "RESSOURCE_INTROUVABLE");
        assertThat(error.get("message").asString()).isEqualTo("Objet introuvable.");
        assertThat(error.has("fields")).as("aucun champ en cause").isFalse();
    }

    @Test
    void requetesInvalides() throws Exception {
        String token = auth.token("ALTERNANT");
        assertError(get("/api/v1/tests/objects/pas-un-uuid", token), 400, "REQUETE_INVALIDE");
        assertError(post("/api/v1/tests/forms", token, "{ illisible"), 400, "REQUETE_INVALIDE");
        JsonNode error = assertError(post("/api/v1/tests/forms", token, "{\"title\": \" \"}"), 400, "REQUETE_INVALIDE");
        assertThat(error.get("message").asString()).isEqualTo("Champ size : obligatoire.");
        assertThat(error.get("fields")).isEqualTo(JSON.readTree("""
                [{"name": "size", "message": "obligatoire"}, {"name": "title", "message": "obligatoire"}]"""));
        JsonNode ruleError = assertError(post("/api/v1/tests/rules", token, "{}"), 400, "REQUETE_INVALIDE");
        assertThat(ruleError.get("fields")).isEqualTo(JSON.readTree("""
                [{"name": "sponsorId", "message": "compte inconnu"}]"""));
        assertError(post("/api/v1/programs", token, "{}"), 405, "METHODE_NON_PERMISE");
    }

    @Test
    void erreurAvantLaRoute() throws Exception {
        assertError(get("/api/v1//programs", auth.token("ALTERNANT")), 400, "REQUETE_INVALIDE");
    }

    @Test
    void erreurImprevueSansDetailTechnique() throws Exception {
        HttpResponse<String> response = get("/api/v1/tests/crash", auth.token("ALTERNANT"));
        assertError(response, 500, "ERREUR_INTERNE");
        assertThat(response.body()).doesNotContain(TestRoutes.SECRET_DETAIL, "IllegalState");
    }

    // --- L'exemple du README : une décision, de l'appel HTTP jusqu'à la base ---

    @Test
    void uneDecisionSurUnSujet() throws Exception {
        UUID owner = UUID.randomUUID();
        String path = "/api/v1/tests/subjects/" + depositSubject(owner) + "/decisions";
        String manager = auth.token("RESPONSABLE_PEDAGOGIQUE");

        assertError(post(path, auth.token("PORTEUR"), "{\"status\": \"PREQUALIFIE\"}"), 403, "ACCES_REFUSE");
        String ownerToken = auth.token((claims) ->
                claims.subject(owner.toString()).claim("roles", List.of("PORTEUR", "RESPONSABLE_PEDAGOGIQUE")));
        JsonNode own = assertError(post(path, ownerToken, "{\"status\": \"PREQUALIFIE\"}"), 403, "ACCES_REFUSE");
        assertThat(own.get("message").asString()).startsWith("Vous êtes le porteur");

        JsonNode missing = assertError(post(path, manager, "{\"status\": \"REFUSE\"}"), 400, "REQUETE_INVALIDE");
        assertThat(missing.get("fields").get(0).get("name").asString()).isEqualTo("reason");
        assertError(post(path, manager, "{\"status\": \"ORIENTE\", \"reason\": \"x\"}"), 400, "REQUETE_INVALIDE");
        assertError(post(path, manager, "{\"status\": \"INVENTE\"}"), 400, "REQUETE_INVALIDE");

        assertThat(post(path, manager, "{\"status\": \"PREQUALIFIE\"}").statusCode())
                .isEqualTo(200);
        assertError(post(path, manager, "{\"status\": \"PREQUALIFIE\"}"), 409, "CHANGEMENT_IMPOSSIBLE");
        assertError(
                post("/api/v1/tests/subjects/" + UUID.randomUUID() + "/decisions", manager, "{\"status\": \"REFUSE\"}"),
                404,
                "RESSOURCE_INTROUVABLE");
    }

    // --- Démarrage et navigateur ---

    @Test
    void seulLeFrontEstAutoriseDepuisUnNavigateur() throws Exception {
        assertThat(preflight("http://localhost:4200").headers().firstValue("Access-Control-Allow-Origin"))
                .hasValue("http://localhost:4200");
        assertThat(preflight("http://localhost:4201").statusCode()).isEqualTo(403);
    }

    @Test
    void sansEmetteurLeDemarrageEstRefuse() {
        assertThatThrownBy(() -> SpringApplication.run(
                        PortailApplication.class, database.applicationArguments("--AUTH_ISSUER_URL=")))
                .rootCause()
                .hasMessageContaining("AUTH_ISSUER_URL est vide");
    }

    @Test
    void bsfAuthInjoignableNestPasUneErreurDeLAppelant() throws Exception {
        // Le port 1 ne répond pas. L'API démarre quand même, et dit que la connexion est indisponible.
        try (ConfigurableApplicationContext alone = SpringApplication.run(
                PortailApplication.class,
                database.applicationArguments(
                        "--AUTH_ISSUER_URL=" + auth.issuer(), "--AUTH_JWKS_URL=http://127.0.0.1:1/jwks"))) {
            HttpRequest request =
                    request(alone, "/api/v1/programs", auth.token("ALTERNANT")).build();
            assertError(send(request), 503, "AUTHENTIFICATION_INDISPONIBLE");
        }
    }

    // --- Outils ---

    private static UUID depositSubject(UUID owner) {
        SubjectContent content = new SubjectContent("Titre", "Problème", "Valeur", "Livrable", null, null, null);
        CurrentUser user = new CurrentUser(owner, Set.of(Role.PORTEUR));
        return new TransactionTemplate(application.getBean(PlatformTransactionManager.class))
                .execute((status) -> application
                        .getBean(StatusEngine.class)
                        .deposit(content, owner, "DIGITAL", user)
                        .id());
    }

    private static void renameProgram(String code, String label) throws Exception {
        try (Connection owner = database.asOwner();
                var sql = owner.prepareStatement("UPDATE program SET label = ? WHERE code = ?")) {
            sql.setString(1, label);
            sql.setString(2, code);
            assertThat(sql.executeUpdate()).isEqualTo(1);
        }
    }

    private static HttpResponse<String> get(String path, String token) throws Exception {
        return send(request(application, path, token).build());
    }

    private static HttpResponse<String> post(String path, String token, String body) throws Exception {
        return send(request(application, path, token)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build());
    }

    private static HttpResponse<String> preflight(String origin) throws Exception {
        return send(request(application, "/api/v1/programs", null)
                .header("Origin", origin)
                .header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Headers", "authorization")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                .build());
    }

    private static HttpRequest.Builder request(ConfigurableApplicationContext target, String path, String token) {
        String port = target.getEnvironment().getProperty("local.server.port");
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        return token == null ? request : request.header("Authorization", "Bearer " + token);
    }

    private static HttpResponse<String> send(HttpRequest request) throws Exception {
        return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static void assertInvalidToken(String token) throws Exception {
        HttpResponse<String> response = get("/api/v1/programs", token);
        assertError(response, 401, "NON_AUTHENTIFIE");
        assertThat(response.headers().firstValue("WWW-Authenticate")).hasValue("Bearer error=\"invalid_token\"");
    }

    private static JsonNode assertError(HttpResponse<String> response, int status, String code) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
        JsonNode error = JSON.readTree(response.body());
        assertThat(error.propertyNames()).contains("timestamp", "status", "code", "message", "path");
        assertThat(error.propertyNames()).isSubsetOf("timestamp", "status", "code", "message", "path", "fields");
        assertThat(error.get("status").asInt()).isEqualTo(status);
        assertThat(error.get("code").asString()).isEqualTo(code);
        assertThat(error.get("path").asString()).isEqualTo(response.uri().getPath());
        assertThat(Instant.parse(error.get("timestamp").asString()))
                .isBefore(Instant.now().plusSeconds(1));
        return error;
    }
}
