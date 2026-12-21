import { AuthConfig } from 'angular-oauth2-oidc';

/**
 * Connexion du Portail à bsf-auth (D-019, D-044) : flux « authorization code » avec PKCE,
 * client public `portail-dev`, sans secret. Contrat : bsf-contracts/auth/openapi.yaml.
 *
 * L'adresse de bsf-auth vient de `config.json` (core/config) : elle change avec l'environnement,
 * sans recompiler. L'adresse de retour suit celle de la page.
 */
export function buildAuthConfig(issuer: string): AuthConfig {
  return {
    issuer,
    clientId: 'portail-dev',
    responseType: 'code',
    redirectUri: `${window.location.origin}/callback`,
    scope: 'openid profile email',
    // Pas de renouvellement silencieux tant qu'ADR-003 n'est pas tranchée : à l'expiration (5 minutes
    // aujourd'hui), la garde relance la connexion ; la session de bsf-auth évite de ressaisir le mot de passe.
    useSilentRefresh: false,
    sessionChecksEnabled: false,
    clearHashAfterLogin: true,
    showDebugInformation: false,
  };
}
