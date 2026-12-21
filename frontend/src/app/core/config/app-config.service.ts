import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { AppConfig } from './app-config.model';

/** Fichier de configuration, relu à chaque chargement de l'application (jamais servi depuis le cache). */
export const CONFIG_URL = '/config.json';

/** Lit `config.json` avant le premier écran ; sans configuration valide, la connexion est impossible. */
@Injectable({ providedIn: 'root' })
export class AppConfigService {
  private readonly http = inject(HttpClient);
  private readonly loaded = signal<AppConfig | null>(null);

  /** Configuration chargée, ou `null` si le fichier est absent ou invalide. */
  readonly config = this.loaded.asReadonly();

  async load(): Promise<void> {
    try {
      const raw = await firstValueFrom(
        this.http.get<unknown>(CONFIG_URL, { headers: { 'Cache-Control': 'no-cache' } }),
      );
      this.loaded.set(parseConfig(raw));
    } catch (error) {
      console.error(`[config] ${CONFIG_URL} illisible ou invalide :`, error);
      this.loaded.set(null);
    }
  }

  /** Préfixes d'API auxquels le jeton d'accès est ajouté : celles de bsf-auth et du Portail. Jamais une API tierce. */
  sendsAccessTokenTo(url: string): boolean {
    const issuer = this.loaded()?.authIssuer;
    const prefixes = issuer ? [`${issuer}/api/`, '/api/'] : ['/api/'];
    return prefixes.some((prefix) => url.toLowerCase().startsWith(prefix.toLowerCase()));
  }
}

/** Valide le contenu de `config.json` ; lève une erreur explicite sinon. */
export function parseConfig(raw: unknown): AppConfig {
  const issuer = (raw as Partial<AppConfig> | null)?.authIssuer;
  if (typeof issuer !== 'string' || !/^https?:\/\/[^/\s]+(\/\S*)?$/.test(issuer) || issuer.endsWith('/')) {
    throw new Error('authIssuer doit être une adresse http(s) absolue, sans barre finale');
  }
  return { authIssuer: issuer };
}
