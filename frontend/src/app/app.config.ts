import {
  ApplicationConfig,
  inject,
  provideAppInitializer,
  provideBrowserGlobalErrorListeners,
} from '@angular/core';
import { provideHttpClient, withInterceptors, withInterceptorsFromDi } from '@angular/common/http';
import { TitleStrategy, provideRouter, withComponentInputBinding } from '@angular/router';
import { OAuthModuleConfig, OAuthStorage, provideOAuthClient } from 'angular-oauth2-oidc';
import { routes } from './app.routes';
import { portailApiInterceptor } from '@core/api/portail-api.interceptor';
import { AuthService } from '@core/auth/auth.service';
import { AppConfigService } from '@core/config/app-config.service';
import { PageTitle } from '@core/layout/page-title';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    // Les paramètres d'une route (`:id`, `data`) arrivent dans les input() de la page.
    provideRouter(routes, withComponentInputBinding()),
    { provide: TitleStrategy, useExisting: PageTitle },
    // L'ordre compte : l'adresse complète d'abord, le jeton ensuite, qui se décide d'après elle.
    provideHttpClient(withInterceptors([portailApiInterceptor]), withInterceptorsFromDi()),
    provideOAuthClient(),
    // L'intercepteur de la bibliothèque ajoute le jeton d'accès aux seules API de bsf-auth et du Portail ;
    // la règle est évaluée à chaque requête, l'adresse de bsf-auth n'étant connue qu'après config.json.
    {
      provide: OAuthModuleConfig,
      useFactory: () => {
        const config = inject(AppConfigService);
        return {
          resourceServer: {
            sendAccessToken: true,
            customUrlValidation: (url: string) => config.sendsAccessTokenTo(url),
          },
        };
      },
    },
    // Jetons en sessionStorage : perdus à la fermeture de l'onglet, jamais en localStorage.
    { provide: OAuthStorage, useFactory: () => sessionStorage },
    // Avant le premier écran : lecture de config.json, découverte OIDC et, au retour de bsf-auth, échange du code.
    provideAppInitializer(() => {
      const config = inject(AppConfigService);
      const auth = inject(AuthService);
      return config.load().then(() => auth.init());
    }),
  ],
};
