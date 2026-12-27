package fr.bsf.portail.program;

import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Route modèle (BSF-99) : à copier pour en écrire une autre. Le contrôleur reçoit et répond, rien de plus. Chaque route
 * dit qui peut l'appeler : un test échoue si {@code @PreAuthorize} manque.
 */
@RestController
@RequestMapping("/api/v1/programs")
class ProgramController {

    private final ProgramService programs;

    ProgramController(ProgramService programs) {
        this.programs = programs;
    }

    /** Toutes les formations, inactives comprises : un ancien projet peut y être rattaché. */
    @GetMapping
    @Operation(summary = "Lister les formations")
    @PreAuthorize("isAuthenticated()")
    List<ProgramResponse> list() {
        return programs.list();
    }
}
