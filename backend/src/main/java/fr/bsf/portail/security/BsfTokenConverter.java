package fr.bsf.portail.security;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Passe d'un jeton déjà vérifié à un {@link CurrentUser}. Les rôles arrivent sans préfixe ; Spring attend
 * {@code ROLE_} devant : on l'ajoute ici, et nulle part ailleurs.
 */
class BsfTokenConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        CurrentUser user = new CurrentUser(userId(jwt), roles(jwt));
        List<SimpleGrantedAuthority> authorities = user.roles().stream()
                .map((role) -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
        return new JwtAuthenticationToken(jwt, user, authorities);
    }

    private static UUID userId(Jwt jwt) {
        try {
            return UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new InvalidBearerTokenException("Le claim sub n'est pas un UUID", ex);
        }
    }

    /** Un rôle que le Portail ne connaît pas ne donne aucun droit, mais ne bloque pas l'utilisateur. */
    private static Set<Role> roles(Jwt jwt) {
        List<String> codes = jwt.getClaimAsStringList("roles");
        Set<Role> roles = EnumSet.noneOf(Role.class);
        for (Role role : Role.values()) {
            if (codes != null && codes.contains(role.name())) {
                roles.add(role);
            }
        }
        return roles;
    }
}
