import { Injectable, computed, inject, signal } from '@angular/core';
import { OAuthService } from 'angular-oauth2-oidc';
import { authConfig } from './auth.config';

/** Utilisateur connecté, lu dans l'id_token — pour l'affichage seulement. */
export interface CurrentUser {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  roles: string[];
}

/**
 * Connexion au Portail par bsf-auth. Les droits ne se décident jamais ici : le serveur les contrôle à
 * partir du jeton d'accès (D-043). Les rôles de l'id_token servent seulement à afficher ou masquer.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly oauth = inject(OAuthService);
  private readonly claims = signal<Record<string, unknown> | null>(null);

  readonly user = computed<CurrentUser | null>(() => {
    const c = this.claims();
    if (!c) {
      return null;
    }
    return {
      id: String(c['sub'] ?? ''),
      email: String(c['email'] ?? ''),
      firstName: String(c['given_name'] ?? ''),
      lastName: String(c['family_name'] ?? ''),
      roles: Array.isArray(c['roles']) ? c['roles'].map(String) : [],
    };
  });

  /** Au démarrage : lit la découverte OIDC et, au retour de bsf-auth, échange le code contre les jetons. */
  async init(): Promise<void> {
    this.oauth.configure(authConfig);
    try {
      await this.oauth.loadDiscoveryDocumentAndTryLogin();
    } catch {
      // bsf-auth injoignable ou code invalide : on reste déconnecté, la garde relancera la connexion.
    }
    this.refreshClaims();
    this.oauth.events.subscribe(() => this.refreshClaims());
  }

  isLoggedIn(): boolean {
    return this.oauth.hasValidAccessToken() && this.oauth.hasValidIdToken();
  }

  /** Part vers la page de connexion de bsf-auth (navigation, jamais AJAX), puis revient sur `target`. */
  login(target: string = '/'): void {
    this.oauth.initCodeFlow(target);
  }

  /** Page demandée avant la connexion, transportée par le paramètre `state`. */
  returnUrl(): string {
    const state = this.oauth.state ? decodeURIComponent(this.oauth.state) : '';
    return state.startsWith('/') && !state.startsWith('//') ? state : '/';
  }

  private refreshClaims(): void {
    const c = this.isLoggedIn() ? (this.oauth.getIdentityClaims() as Record<string, unknown>) : null;
    this.claims.set(c);
  }
}
