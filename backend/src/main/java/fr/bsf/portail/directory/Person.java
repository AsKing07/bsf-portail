package fr.bsf.portail.directory;

import fr.bsf.portail.security.Role;
import java.util.Set;
import java.util.UUID;

/**
 * Un compte de {@code bsf-auth}, tel que le Portail a besoin de le connaître. À lire, jamais à enregistrer : en base, on
 * ne garde que {@code id}.
 *
 * @param programCode formation d'un alternant, {@code null} pour les autres
 * @param cohort promotion d'un alternant, {@code null} pour les autres
 * @param entityCode entité de rattachement, {@code null} si elle n'est pas renseignée
 */
public record Person(
        UUID id,
        String firstName,
        String lastName,
        boolean active,
        Set<Role> roles,
        String programCode,
        String cohort,
        String entityCode) {

    public String fullName() {
        return firstName + " " + lastName;
    }

    public boolean has(Role role) {
        return roles.contains(role);
    }
}
