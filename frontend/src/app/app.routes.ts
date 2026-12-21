import { inject } from '@angular/core';
import { Router, Routes } from '@angular/router';
import { authGuard } from '@core/auth/auth.guard';
import { AuthService } from '@core/auth/auth.service';

/**
 * Routes du Portail. Chaque écran est chargé à la demande (loadComponent) : une fonctionnalité qui
 * grandit reçoit son propre fichier de routes (features/<nom>/<nom>.routes.ts, chargé par loadChildren).
 */
export const routes: Routes = [
  {
    path: 'callback',
    loadComponent: () => import('@features/auth/callback/callback-page').then((m) => m.CallbackPage),
    title: 'Connexion — Portail B-School Factory',
  },
  {
    path: 'service-indisponible',
    // Seulement quand la connexion est réellement impossible ; sinon, retour à l'accueil.
    canActivate: [() => inject(AuthService).unavailable() || inject(Router).parseUrl('/')],
    loadComponent: () => import('@features/auth/indisponible/indisponible-page').then((m) => m.IndisponiblePage),
    title: 'Service indisponible — Portail B-School Factory',
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('@features/accueil/accueil-page').then((m) => m.AccueilPage),
    title: 'Accueil — Portail B-School Factory',
  },
  { path: '**', redirectTo: '' },
];
