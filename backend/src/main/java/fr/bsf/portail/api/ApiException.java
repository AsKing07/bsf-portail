package fr.bsf.portail.api;

import java.util.List;
import org.springframework.http.HttpStatus;

/**
 * Refus prévu par une règle : à lever depuis un service, il devient une réponse au format commun. Une méthode par cas
 * courant, pour que les mêmes situations donnent partout le même statut et le même code.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final List<ApiError.Field> fields;

    public ApiException(HttpStatus status, String code, String message) {
        this(status, code, message, List.of());
    }

    private ApiException(HttpStatus status, String code, String message, List<ApiError.Field> fields) {
        super(message);
        this.status = status;
        this.code = code;
        this.fields = fields;
    }

    /** 400 : un champ est refusé par une règle que {@code @Valid} ne sait pas vérifier. Le front l'affiche dessous. */
    public static ApiException invalidField(String field, String message) {
        return new ApiException(
                HttpStatus.BAD_REQUEST,
                "REQUETE_INVALIDE",
                "Champ " + field + " : " + message + ".",
                List.of(new ApiError.Field(field, message)));
    }

    /** 409 : la demande est correcte, mais l'état actuel de l'objet ne la permet pas. {@code code} dit pourquoi. */
    public static ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }

    /** 404 : l'objet demandé n'existe pas. */
    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "RESSOURCE_INTROUVABLE", message);
    }

    /** 403 : l'utilisateur a le bon rôle, mais pas le bon lien avec l'objet (son sujet, son équipe, sa formation). */
    public static ApiException forbidden(String message) {
        return new ApiException(HttpStatus.FORBIDDEN, "ACCES_REFUSE", message);
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }

    List<ApiError.Field> fields() {
        return fields;
    }
}
