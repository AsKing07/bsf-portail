package fr.bsf.portail.api;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Un faux {@code bsf-auth} pour les tests : il publie une clé publique et signe des jetons de la forme fixée par le
 * contrat. Les clés sont tirées au hasard à chaque exécution : aucune n'est écrite dans le dépôt.
 */
final class TestTokens implements AutoCloseable {

    private final HttpServer server;
    private final RSAKey key;

    TestTokens() throws IOException, JOSEException {
        key = newKey();
        byte[] jwks = new JWKSet(key.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/.well-known/jwks.json", (exchange) -> {
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, jwks.length);
            exchange.getResponseBody().write(jwks);
            exchange.close();
        });
        server.start();
    }

    String issuer() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    /** Un jeton d'accès valide, pour un utilisateur fictif qui a ces rôles. */
    String token(String... roles) {
        return token((claims) -> claims.claim("roles", List.of(roles)));
    }

    /** Un jeton d'accès valide, dont le test modifie ensuite un élément. */
    String token(Consumer<JWTClaimsSet.Builder> change) {
        return sign(key, change);
    }

    /** Un jeton correct en tout, mais signé par une clé que bsf-auth ne publie pas. */
    String signedByUnknownKey() {
        try {
            return sign(newKey(), (claims) -> {});
        } catch (JOSEException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static RSAKey newKey() throws JOSEException {
        return new RSAKeyGenerator(2048).keyID(UUID.randomUUID().toString()).generate();
    }

    private String sign(RSAKey signingKey, Consumer<JWTClaimsSet.Builder> change) {
        Instant now = Instant.now();
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                .issuer(issuer())
                .subject(UUID.randomUUID().toString())
                .audience("portail-dev")
                .claim("email", "alice.martin@exemple.test")
                .claim("roles", List.of("ALTERNANT"))
                .claim("scope", "openid profile email")
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(300)));
        change.accept(claims);
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256)
                        .keyID(signingKey.getKeyID())
                        .build(),
                claims.build());
        try {
            jwt.sign(new RSASSASigner(signingKey));
        } catch (JOSEException ex) {
            throw new IllegalStateException(ex);
        }
        return jwt.serialize();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
