package fr.bsf.portail.api;

import fr.bsf.portail.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Routes qui n'existent que dans les tests, pour provoquer chaque cas d'erreur du socle. */
@RestController
@RequestMapping("/api/v1/tests")
class TestRoutes {

    static final String SECRET_DETAIL = "SELECT mot_de_passe FROM table_interne";

    record Form(
            @NotBlank(message = "obligatoire") String title,
            @NotNull(message = "obligatoire") Integer size) {}

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    Map<String, Object> me(@AuthenticationPrincipal CurrentUser user) {
        return Map.of("id", user.id(), "roles", user.roles());
    }

    @GetMapping("/referent")
    @PreAuthorize("hasAnyRole('REFERENT_M2I', 'REFERENT_MAALSI')")
    String reserved() {
        return "réservé";
    }

    @GetMapping("/objects/{id}")
    @PreAuthorize("isAuthenticated()")
    String object(@PathVariable UUID id) {
        throw ApiException.notFound("Objet introuvable.");
    }

    @PostMapping("/forms")
    @PreAuthorize("isAuthenticated()")
    void form(@Valid @RequestBody Form form) {}

    @PostMapping("/rules")
    @PreAuthorize("isAuthenticated()")
    void rule() {
        throw ApiException.invalidField("sponsorId", "compte inconnu");
    }

    @GetMapping("/crash")
    @PreAuthorize("isAuthenticated()")
    void crash() {
        throw new IllegalStateException(SECRET_DETAIL);
    }
}
