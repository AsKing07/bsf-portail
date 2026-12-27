package fr.bsf.portail.security;

import java.util.Set;
import java.util.UUID;

/**
 * L'utilisateur qui appelle, lu dans son jeton. À recevoir en paramètre d'une route :
 * {@code @AuthenticationPrincipal CurrentUser user}. {@code id} est l'identifiant à enregistrer
 * ({@code owner_id}, {@code author_id}…), jamais une adresse e-mail.
 */
public record CurrentUser(UUID id, Set<Role> roles) {

    public CurrentUser {
        roles = Set.copyOf(roles);
    }

    public boolean has(Role role) {
        return roles.contains(role);
    }
}
