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

  /** Adresse complète d'une route du Portail. Rarement utile : un appel à `/api/...` suffit (portailApiInterceptor). */
  portailUrl(path: string): string {
    return `${this.loaded()?.portailApi ?? ''}${path}`;
  }

  /** Adresse complète d'une route de bsf-auth, ex. `authUrl('/api/v1/entities')`. */
  authUrl(path: string): string {
    return `${this.loaded()?.authIssuer ?? ''}${path}`;
  }

  /** Le jeton d'accès part vers les seules API de bsf-auth et du Portail. Jamais vers une API tierce. */
  sendsAccessTokenTo(url: string): boolean {
    const config = this.loaded();
    return (
      config !== null &&
      [config.authIssuer, config.portailApi].some((origin) =>
        url.toLowerCase().startsWith(`${origin}/api/`.toLowerCase()),
      )
    );
  }
}

/** Valide le contenu de `config.json` ; lève une erreur explicite sinon. */
export function parseConfig(raw: unknown): AppConfig {
  const values = (raw ?? {}) as Partial<AppConfig>;
  return {
    authIssuer: address(values.authIssuer, 'authIssuer'),
    portailApi: address(values.portailApi, 'portailApi'),
  };
}

function address(value: unknown, key: string): string {
  if (
    typeof value !== 'string' ||
    !/^https?:\/\/[^/\s]+(\/\S*)?$/.test(value) ||
    value.endsWith('/')
  ) {
    throw new Error(`${key} doit être une adresse http(s) absolue, sans barre finale`);
  }
  return value;
}
