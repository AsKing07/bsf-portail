package fr.bsf.portail.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

/** Lecture commune des projets. Voir {@link SubjectRepository} pour écrire une liste propre à un écran. */
public interface ProjectRepository extends Repository<Project, UUID> {

    Optional<Project> findById(UUID id);

    /** Le projet né de ce sujet, s'il a été cadré. */
    Optional<Project> findBySubjectId(UUID subjectId);

    /** Réservé à {@link StatusEngine#frame}, qui écrit aussi les jalons et la première ligne d'historique. */
    Project save(Project project);
}
