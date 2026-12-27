import { Injectable, computed, inject, signal } from '@angular/core';
import { OAuthService } from 'angular-oauth2-oidc';
import { AppConfigService } from '@core/config/app-config.service';
import { buildAuthConfig } from './auth.config';
import { CurrentUser } from './current-user.model';
import { RoleCode } from './roles';

/**
 * Connexion au Portail par bsf-auth. Les droits ne se décident jamais ici : le serveur les contrôle à
 * partir du jeton d'accès (D-043). Les rôles de l'id_token servent seulement à afficher ou masquer.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly oauth = inject(OAuthService);
  private readonly appConfig = inject(AppConfigService);
  private readonly claims = signal<Record<string, unknown> | null>(null);
  private readonly unreachable = signal(false);

  /** Vrai si la connexion est impossible : configuration invalide ou bsf-auth injoignable au démarrage. */
  readonly unavailable = this.unreachable.asReadonly();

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

  /**
   * Au démarrage, après la lecture de la configuration : lit la découverte OIDC de bsf-auth puis, au retour
   * de la page de connexion, échange le code contre les jetons.
   */
  async init(): Promise<void> {
    const config = this.appConfig.config();
    if (!config) {
      this.unreachable.set(true);
      return;
    }
    this.oauth.configure(buildAuthConfig(config.authIssuer));
    try {
      await this.oauth.loadDiscoveryDocument();
    } catch (error) {
      // Mauvaise adresse, bsf-auth arrêté, ou origine du Portail refusée par son CORS.
      console.error(`[auth] bsf-auth injoignable à ${config.authIssuer} :`, error);
      this.unreachable.set(true);
      return;
    }
    try {
      await this.oauth.tryLogin();
    } catch {
      // Code invalide ou expiré : on reste déconnecté, la page /callback propose de réessayer.
    }
    this.refreshClaims();
    this.oauth.events.subscribe(() => this.refreshClaims());
  }

  isLoggedIn(): boolean {
    return this.oauth.hasValidAccessToken() && this.oauth.hasValidIdToken();
  }

  /** Au moins un de ces rôles : pour afficher ou masquer, jamais pour protéger une donnée. */
  hasRole(...roles: RoleCode[]): boolean {
    return roles.some((role) => this.user()?.roles.includes(role));
  }

  /**
   * Le jeton d'accès expire-t-il dans moins de `minutes` ? Faux si le jeton vient d'être émis : avec une durée réglée
   * plus courte que `minutes`, on repartirait sans fin vers bsf-auth.
   */
  expiresWithin(minutes: number): boolean {
    const now = Date.now();
    const issuedAt = Number(this.claims()?.['iat'] ?? 0) * 1000;
    const recent = now - issuedAt < 60_000;
    return !recent && this.oauth.getAccessTokenExpiration() - now < minutes * 60_000;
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
    const c = this.isLoggedIn()
      ? (this.oauth.getIdentityClaims() as Record<string, unknown>)
      : null;
    this.claims.set(c);
  }
}
