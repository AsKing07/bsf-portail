package fr.bsf.portail.program;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Règles et transactions. En lecture seule par défaut ; une écriture se déclare par {@code @Transactional}. */
@Service
@Transactional(readOnly = true)
public class ProgramService {

    private final ProgramRepository programs;

    ProgramService(ProgramRepository programs) {
        this.programs = programs;
    }

    List<ProgramResponse> list() {
        return programs.findAllByOrderByCode().stream().map(ProgramResponse::of).toList();
    }

    /** Cette formation existe-t-elle, et accepte-t-elle de nouveaux projets ? */
    public boolean isOpen(String code) {
        return programs.existsByCodeAndActiveTrue(code);
    }
}
