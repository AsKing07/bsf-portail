package fr.bsf.portail.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

/**
 * Lecture commune des sujets. Une liste propre à un écran s'écrit dans le dossier de cet écran, dans son propre
 * {@code Repository} : chacun travaille dans ses fichiers.
 */
public interface SubjectRepository extends Repository<Subject, UUID> {

    Optional<Subject> findById(UUID id);

    long count();

    /** Réservé à {@link StatusEngine#deposit}, qui écrit aussi la première ligne d'historique. */
    Subject save(Subject subject);
}
