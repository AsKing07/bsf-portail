package fr.bsf.portail.directory;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * L'annuaire : qui se cache derrière un identifiant. Les comptes appartiennent à {@code bsf-auth} ; le reste du code ne
 * connaît que cette interface.
 *
 * <p>En attendant les routes de {@code bsf-auth} (BSF-70), {@link FakeUserDirectory} répond à sa place. BSF-70 écrira une
 * autre classe derrière la même interface, sans toucher à ceux qui l'utilisent.
 */
public interface UserDirectory {

    String UNKNOWN = "Compte inconnu";

    Optional<Person> find(UUID id);

    /** Les comptes trouvés, dans un ordre quelconque. Un identifiant inconnu est ignoré. */
    List<Person> findAll(Collection<UUID> ids);

    /**
     * Comptes <strong>actifs</strong> dont le prénom ou le nom contient ce texte, sans tenir compte des accents ni des
     * majuscules. Sert à choisir un sponsor (D-109). Moins de deux caractères : aucun résultat.
     */
    List<Person> searchActive(String text);

    /** Alternants <strong>actifs</strong> d'une formation, par ordre alphabétique. Sert à composer une équipe. */
    List<Person> activeApprentices(String programCode);

    /** Nom à afficher pour chaque identifiant, en un seul appel : à préférer à {@link #find} dans une liste. */
    default Map<UUID, String> names(Collection<UUID> ids) {
        Map<UUID, String> known = findAll(ids).stream().collect(Collectors.toMap(Person::id, Person::fullName));
        return ids.stream()
                .distinct()
                .collect(Collectors.toMap(Function.identity(), (id) -> known.getOrDefault(id, UNKNOWN)));
    }
}
