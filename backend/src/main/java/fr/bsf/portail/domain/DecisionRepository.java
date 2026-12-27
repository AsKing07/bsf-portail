package fr.bsf.portail.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

/** L'historique se lit d'ici. Il s'écrit par {@link StatusEngine} seulement. */
public interface DecisionRepository extends Repository<Decision, UUID> {

    List<Decision> findBySubjectIdOrderByCreatedAt(UUID subjectId);

    List<Decision> findByProjectIdOrderByCreatedAt(UUID projectId);

    /** Réservé à {@link StatusEngine}. */
    Decision save(Decision decision);
}
