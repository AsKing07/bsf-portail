package fr.bsf.portail.api;

import fr.bsf.portail.domain.StatusEngine;
import fr.bsf.portail.domain.Subject;
import fr.bsf.portail.domain.SubjectRepository;
import fr.bsf.portail.domain.SubjectStatus;
import fr.bsf.portail.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** L'exemple du README, « Sujets, projets et changements de statut », pour vérifier qu'il fonctionne tel quel. */
final class DecisionExample {

    record DecisionRequest(
            @NotNull(message = "obligatoire") SubjectStatus status,

            @Size(max = 2000, message = "2 000 caractères au plus")
            String reason) {}

    @RestController
    static class ExampleController {

        private final ExampleService qualification;

        ExampleController(ExampleService qualification) {
            this.qualification = qualification;
        }

        @PostMapping("/api/v1/tests/subjects/{id}/decisions")
        @PreAuthorize("hasRole('RESPONSABLE_PEDAGOGIQUE')")
        void decide(
                @PathVariable UUID id,
                @Valid @RequestBody DecisionRequest request,
                @AuthenticationPrincipal CurrentUser user) {
            qualification.decide(id, request, user);
        }
    }

    @Service
    static class ExampleService {

        private final SubjectRepository subjects;
        private final StatusEngine engine;

        ExampleService(SubjectRepository subjects, StatusEngine engine) {
            this.subjects = subjects;
            this.engine = engine;
        }

        @Transactional
        void decide(UUID id, DecisionRequest request, CurrentUser user) {
            Subject subject = subjects.findById(id).orElseThrow(() -> ApiException.notFound("Ce sujet n'existe pas."));
            engine.change(subject, request.status(), request.reason(), user);
        }
    }

    private DecisionExample() {}
}
