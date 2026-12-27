package fr.bsf.portail.api;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Traduit toute erreur d'une route dans le format commun. */
@RestControllerAdvice
class ApiExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** Refus prévus par nos règles. */
    @ExceptionHandler
    ResponseEntity<ApiError> refused(ApiException ex, HttpServletRequest request) {
        ApiError error = ApiError.of(ex.status(), ex.code(), ex.getMessage(), request);
        return ResponseEntity.status(ex.status()).body(error.withFields(ex.fields()));
    }

    /** Champ obligatoire absent, texte trop long… : tous les champs en cause sont listés, le message nomme le premier. */
    @ExceptionHandler
    ResponseEntity<ApiError> invalidField(MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<ApiError.Field> fields = ex.getBindingResult().getFieldErrors().stream()
                .map((error) -> new ApiError.Field(error.getField(), error.getDefaultMessage()))
                .sorted(Comparator.comparing(ApiError.Field::name).thenComparing(ApiError.Field::message))
                .toList();
        String message = fields.isEmpty()
                ? "La requête est invalide."
                : "Champ " + fields.getFirst().name() + " : "
                        + fields.getFirst().message() + ".";
        ApiError error = ApiError.of(HttpStatus.BAD_REQUEST, "REQUETE_INVALIDE", message, request);
        return ResponseEntity.badRequest().body(error.withFields(fields));
    }

    /** JSON illisible, ou valeur du mauvais type dans l'adresse (un UUID mal écrit, par exemple). */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<ApiError> unreadable(Exception ex, HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "REQUETE_INVALIDE", "La requête est invalide.", request);
    }

    /** Laissées à Spring Security, qui distingue 401 et 403 : voir {@link ApiSecurityErrors}. */
    @ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})
    void security(RuntimeException ex) {
        throw ex;
    }

    /** Tout le reste : les refus de Spring (route inconnue, méthode non permise…), sinon une erreur imprévue. */
    @ExceptionHandler
    ResponseEntity<ApiError> other(Exception ex, HttpServletRequest request) {
        if (ex instanceof ErrorResponse refusal && refusal.getStatusCode().is4xxClientError()) {
            return switch (HttpStatus.valueOf(refusal.getStatusCode().value())) {
                case NOT_FOUND ->
                    respond(HttpStatus.NOT_FOUND, "RESSOURCE_INTROUVABLE", "Cette adresse n'existe pas.", request);
                case METHOD_NOT_ALLOWED ->
                    respond(
                            HttpStatus.METHOD_NOT_ALLOWED,
                            "METHODE_NON_PERMISE",
                            "Cette adresse n'accepte pas la méthode " + request.getMethod() + ".",
                            request);
                default -> respond(HttpStatus.BAD_REQUEST, "REQUETE_INVALIDE", "La requête est invalide.", request);
            };
        }
        // Le détail reste dans nos journaux : il pourrait révéler une requête SQL ou un nom de table.
        LOG.error("Erreur imprévue sur {} {}", request.getMethod(), request.getRequestURI(), ex);
        return respond(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "ERREUR_INTERNE",
                "Une erreur est survenue. Réessayez plus tard.",
                request);
    }

    private static ResponseEntity<ApiError> respond(
            HttpStatus status, String code, String message, HttpServletRequest request) {
        return ResponseEntity.status(status).body(ApiError.of(status, code, message, request));
    }
}
