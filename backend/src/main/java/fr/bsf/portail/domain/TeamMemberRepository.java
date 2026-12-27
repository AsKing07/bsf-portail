package fr.bsf.portail.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface TeamMemberRepository extends Repository<TeamMember, UUID> {

    Optional<TeamMember> findById(UUID id);

    /** L'équipe actuelle. */
    List<TeamMember> findByProjectIdAndRemovedAtIsNullOrderByAssignedAt(UUID projectId);

    /** L'équipe actuelle et les anciens membres. */
    List<TeamMember> findByProjectIdOrderByAssignedAt(UUID projectId);

    /** L'affectation en cours d'un alternant : une au plus, tous projets confondus (RG-06). */
    Optional<TeamMember> findByUserIdAndRemovedAtIsNull(UUID userId);

    TeamMember save(TeamMember member);
}
