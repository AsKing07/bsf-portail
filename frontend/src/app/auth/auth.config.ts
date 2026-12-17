import { AuthConfig } from 'angular-oauth2-oidc';

/**
 * Connexion du Portail à bsf-auth (D-019, D-044) : flux « authorization code » avec PKCE,
 * client public `portail-dev`, sans secret. Contrat : bsf-contracts/auth/openapi.yaml.
 *
 * Valeurs de développement (D-076). Les adresses de production viendront avec l'hébergement (ADR-006).
 */
export const BSF_AUTH_ISSUER = 'http://localhost:9000';

export const authConfig: AuthConfig = {
  issuer: BSF_AUTH_ISSUER,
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

/** Préfixes d'API auxquels l'intercepteur ajoute le jeton d'accès. Jamais une API tierce. */
export const API_WITH_ACCESS_TOKEN = [`${BSF_AUTH_ISSUER}/api/`, '/api/'];
