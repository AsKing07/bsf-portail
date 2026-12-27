package fr.bsf.portail.api;

import org.springframework.http.HttpStatus;

/**
 * Refus prévu par une règle : à lever depuis un service, il devient une réponse au format commun. Une méthode par cas
 * courant, pour que les mêmes situations donnent partout le même statut et le même code.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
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
}
