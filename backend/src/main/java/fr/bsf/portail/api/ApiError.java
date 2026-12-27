package fr.bsf.portail.api;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import org.springframework.http.HttpStatus;

/**
 * Format d'erreur commun aux trois produits (schéma {@code Error} des contrats). {@code code} est stable et en
 * français (D-074) ; {@code message} est destiné à l'affichage. Aucun détail technique n'y figure jamais.
 */
public record ApiError(Instant timestamp, int status, String code, String message, String path) {

    static ApiError of(HttpStatus status, String code, String message, String path) {
        return new ApiError(Instant.now(), status.value(), code, message, path);
    }

    static ApiError of(HttpStatus status, String code, String message, HttpServletRequest request) {
        return of(status, code, message, request.getRequestURI());
    }
}
