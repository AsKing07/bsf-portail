import { inject, isDevMode } from '@angular/core';
import { Router, Routes } from '@angular/router';
import { authGuard } from '@core/auth/auth.guard';
import { AuthService } from '@core/auth/auth.service';
import { comptesRoutes } from '@features/comptes/comptes.routes';
import { equipeRoutes } from '@features/equipe/equipe.routes';
import { projetsRoutes } from '@features/projets/projets.routes';
import { qualificationRoutes } from '@features/qualification/qualification.routes';
import { sujetsRoutes } from '@features/sujets/sujets.routes';

/**
 * Routes du Portail. Chaque fonctionnalité a son fichier (features/<nom>/<nom>.routes.ts) : deux personnes ne modifient
 * pas le même. Chaque écran est chargé à la demande (loadComponent). Titre affiché : voir PageTitle.
 */
export const routes: Routes = [
  {
    path: 'callback',
    loadComponent: () =>
      import('@features/auth/callback/callback-page').then((m) => m.CallbackPage),
    title: 'Connexion',
  },
  {
    path: 'service-indisponible',
    // Seulement quand la connexion est réellement impossible ; sinon, retour à l'accueil.
    canActivate: [() => inject(AuthService).unavailable() || inject(Router).parseUrl('/')],
    loadComponent: () =>
      import('@features/auth/indisponible/indisponible-page').then((m) => m.IndisponiblePage),
    title: 'Service indisponible',
  },
  {
    // Toute page ci-dessous exige une connexion.
    path: '',
    canActivateChild: [authGuard],
    children: [
      {
        path: '',
        pathMatch: 'full',
        loadComponent: () => import('@features/accueil/accueil-page').then((m) => m.AccueilPage),
        title: 'Accueil',
      },
      {
        path: 'acces-refuse',
        loadComponent: () =>
          import('@features/acces-refuse/acces-refuse-page').then((m) => m.AccesRefusePage),
        title: 'Accès refusé',
      },
      {
        // Tous les composants communs, et un appel complet à l'API. En développement seulement.
        path: 'catalogue',
        canMatch: [() => isDevMode()],
        loadComponent: () =>
          import('@features/catalogue/catalogue-page').then((m) => m.CataloguePage),
        title: 'Catalogue des composants',
      },
      ...sujetsRoutes,
      ...qualificationRoutes,
      ...projetsRoutes,
      ...equipeRoutes,
      ...comptesRoutes,
    ],
  },
  { path: '**', redirectTo: '' },
];
