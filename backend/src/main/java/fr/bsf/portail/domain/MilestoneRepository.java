package fr.bsf.portail.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface MilestoneRepository extends Repository<Milestone, UUID> {

    Optional<Milestone> findById(UUID id);

    List<Milestone> findByProjectIdOrderByDueDateAscTitleAsc(UUID projectId);

    Milestone save(Milestone milestone);
}
