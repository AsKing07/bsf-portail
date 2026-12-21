import {
  ApplicationConfig,
  inject,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideHttpClient, withInterceptorsFromDi } from '@angular/common/http';
import { provideRouter } from '@angular/router';
import { OAuthStorage, provideOAuthClient } from 'angular-oauth2-oidc';
import { routes } from './app.routes';
import { API_WITH_ACCESS_TOKEN } from '@core/auth/auth.config';
import { AuthService } from '@core/auth/auth.service';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    provideHttpClient(withInterceptorsFromDi()),
    // L'intercepteur de la bibliothèque ajoute le jeton d'accès aux seules API listées.
    provideOAuthClient({ resourceServer: { allowedUrls: API_WITH_ACCESS_TOKEN, sendAccessToken: true } }),
    // Jetons en sessionStorage : perdus à la fermeture de l'onglet, jamais en localStorage.
    { provide: OAuthStorage, useFactory: () => sessionStorage },
    // Avant le premier écran : découverte OIDC et, au retour de bsf-auth, échange du code.
    provideAppInitializer(() => inject(AuthService).init()),
  ],
};
