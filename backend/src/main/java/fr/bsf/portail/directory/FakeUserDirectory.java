package fr.bsf.portail.directory;

import fr.bsf.portail.security.Role;
import java.text.Normalizer;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Annuaire <strong>fictif</strong>, en mémoire, en attendant BSF-70. Les six premiers comptes sont ceux de
 * {@code bsf-auth} : mêmes identifiants, on peut donc se connecter avec. Les six suivants n'existent qu'ici : ils
 * apparaissent à l'écran, mais personne ne peut se connecter à leur place.
 */
@Component
public class FakeUserDirectory implements UserDirectory {

    // Comptes de bsf-auth
    public static final UUID ALICE = UUID.fromString("0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c");
    public static final UUID HUGO = UUID.fromString("7c3a8d9b-1e0f-4a2b-9c4d-4e5f6a7b8c9d");
    public static final UUID BRUNO = UUID.fromString("1c7a2d3b-5e4f-4a6b-9c7d-8e9f0a1b2c3d");
    public static final UUID CLAIRE = UUID.fromString("2d8b3e4c-6f5a-4b7c-8d9e-9f0a1b2c3d4e");
    public static final UUID DAVID = UUID.fromString("3e9c4f5d-7a6b-4c8d-9e0f-0a1b2c3d4e5f");
    public static final UUID FANNY = UUID.fromString("5a1e6b7f-9c8d-4e0f-9a2b-2c3d4e5f6a7b");

    // Seulement ici
    public static final UUID EMILIE = UUID.fromString("6b2f7c8a-0d9e-4f1a-8b3c-3d4e5f6a7b8c");
    public static final UUID GABRIEL = UUID.fromString("8d4b9e0c-2f1a-4b3c-9d5e-5f6a7b8c9d0e");
    public static final UUID LEO = UUID.fromString("9e5c0f1d-3a2b-4c4d-8e6f-6a7b8c9d0e1f");
    public static final UUID JULES = UUID.fromString("a06d1a2e-4b3c-4d5e-9f7a-7b8c9d0e1f2a");
    public static final UUID INES = UUID.fromString("b17e2b3f-5c4d-4e6f-8a8b-8c9d0e1f2a3b");
    public static final UUID KARIM = UUID.fromString("c28f3c4a-6d5e-4f7a-9b9c-9d0e1f2a3b4c");

    private static final List<Person> PEOPLE = List.of(
            apprentice(ALICE, "Alice", "Martin", true, "M2I"),
            apprentice(HUGO, "Hugo", "Nguyen", true, "M2I"),
            apprentice(BRUNO, "Bruno", "Petit", false, "MAALSI"),
            staff(CLAIRE, "Claire", "Durand", null, Role.TUTEUR),
            staff(DAVID, "David", "Leroy", null, Role.REFERENT_M2I),
            staff(FANNY, "Fanny", "Moreau", null, Role.RESPONSABLE_PEDAGOGIQUE, Role.PORTEUR),
            staff(EMILIE, "Émilie", "Robert", "RELATION_CLIENT", Role.PORTEUR),
            staff(GABRIEL, "Gabriel", "Simon", null, Role.REFERENT_MAALSI),
            staff(LEO, "Léo", "Garnier", "DIGITAL", Role.EXPERT),
            apprentice(JULES, "Jules", "Michel", true, "M2I"),
            apprentice(INES, "Inès", "Laurent", true, "MAALSI"),
            apprentice(KARIM, "Karim", "Lefebvre", true, "MAALSI"));

    @Override
    public Optional<Person> find(UUID id) {
        return PEOPLE.stream().filter((person) -> person.id().equals(id)).findFirst();
    }

    @Override
    public List<Person> findAll(Collection<UUID> ids) {
        return PEOPLE.stream().filter((person) -> ids.contains(person.id())).toList();
    }

    @Override
    public List<Person> searchActive(String text) {
        String wanted = simplify(text);
        if (wanted.length() < 2) {
            return List.of();
        }
        return PEOPLE.stream()
                .filter((person) ->
                        person.active() && simplify(person.fullName()).contains(wanted))
                .sorted(BY_NAME)
                .toList();
    }

    @Override
    public List<Person> activeApprentices(String programCode) {
        return PEOPLE.stream()
                .filter((person) -> person.active()
                        && person.has(Role.ALTERNANT)
                        && person.programCode().equals(programCode))
                .sorted(BY_NAME)
                .toList();
    }

    private static final Comparator<Person> BY_NAME =
            Comparator.comparing(Person::lastName).thenComparing(Person::firstName);

    /** « Émilie » et « emilie » deviennent le même texte. */
    private static String simplify(String text) {
        return Normalizer.normalize(text.strip(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    private static Person apprentice(UUID id, String firstName, String lastName, boolean active, String program) {
        return new Person(id, firstName, lastName, active, Set.of(Role.ALTERNANT), program, "2025-2027", null);
    }

    private static Person staff(UUID id, String firstName, String lastName, String entity, Role... roles) {
        return new Person(id, firstName, lastName, true, Set.of(roles), null, null, entity);
    }
}
