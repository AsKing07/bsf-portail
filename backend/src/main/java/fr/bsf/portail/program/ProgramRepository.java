package fr.bsf.portail.program;

import java.util.List;
import org.springframework.data.repository.Repository;

/**
 * Requêtes sur les formations. On étend {@link Repository}, qui est vide, et non {@code JpaRepository} : on ne déclare
 * que ce dont on a besoin, et aucune méthode {@code delete} n'existe. Rien ne se supprime dans le Portail (RG-12), et le
 * compte applicatif n'en a pas le droit.
 */
interface ProgramRepository extends Repository<Program, String> {

    List<Program> findAllByOrderByCode();

    boolean existsByCodeAndActiveTrue(String code);
}
