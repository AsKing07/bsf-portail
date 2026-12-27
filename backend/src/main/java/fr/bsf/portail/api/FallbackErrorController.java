package fr.bsf.portail.api;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Dernier filet : une erreur survenue avant d'atteindre une route garde elle aussi le format commun. */
@RestController
class FallbackErrorController implements ErrorController {

    @RequestMapping("/error")
    ResponseEntity<ApiError> error(HttpServletRequest request) {
        Object code = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        String path = String.valueOf(request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI));
        if (code instanceof Integer status && status >= 400 && status < 500) {
            return ResponseEntity.badRequest()
                    .body(ApiError.of(HttpStatus.BAD_REQUEST, "REQUETE_INVALIDE", "La requête est invalide.", path));
        }
        return ResponseEntity.internalServerError()
                .body(ApiError.of(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "ERREUR_INTERNE",
                        "Une erreur est survenue. Réessayez plus tard.",
                        path));
    }
}
