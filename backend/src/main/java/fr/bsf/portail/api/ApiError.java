package fr.bsf.portail.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;

/**
 * Format d'erreur commun aux trois produits (schéma {@code Error} des contrats). {@code code} est stable et en
 * français (D-074) ; {@code message} est destiné à l'affichage. {@code fields} n'apparaît que si des champs sont en
 * cause : c'est un ajout du Portail, pour son front. Aucun détail technique n'y figure jamais.
 */
public record ApiError(
        Instant timestamp,
        int status,
        String code,
        String message,
        String path,
        @JsonInclude(JsonInclude.Include.NON_EMPTY) List<Field> fields) {

    /** Un champ refusé : son nom dans la requête, et ce qui ne va pas. */
    public record Field(String name, String message) {}

    static ApiError of(HttpStatus status, String code, String message, String path) {
        return new ApiError(Instant.now(), status.value(), code, message, path, List.of());
    }

    static ApiError of(HttpStatus status, String code, String message, HttpServletRequest request) {
        return of(status, code, message, request.getRequestURI());
    }

    ApiError withFields(List<Field> invalid) {
        return new ApiError(timestamp, status, code, message, path, invalid);
    }
}
