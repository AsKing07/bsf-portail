import { Routes } from '@angular/router';
import { roleGuard } from '@core/auth/role.guard';

/** Lot 3 — du sujet orienté au projet, et la fiche projet. */
export const projetsRoutes: Routes = [
  {
    // BSF-65
    path: 'cadrage',
    canActivate: [roleGuard('REFERENT_M2I', 'REFERENT_MAALSI', 'RESPONSABLE_PEDAGOGIQUE')],
    loadComponent: () =>
      import('@shared/a-construire/a-construire-page').then((m) => m.AConstruirePage),
    title: 'Sujets à cadrer',
    data: { heading: 'Sujets à cadrer' },
  },
  {
    path: 'projets',
    canActivate: [roleGuard('REFERENT_M2I', 'REFERENT_MAALSI', 'RESPONSABLE_PEDAGOGIQUE')],
    loadComponent: () =>
      import('@shared/a-construire/a-construire-page').then((m) => m.AConstruirePage),
    title: 'Projets de mon cadre',
    data: { heading: 'Projets de mon cadre' },
  },
  {
    // BSF-66. Pas de rôle ici : l'accès dépend du lien avec le projet, que seule l'API connaît.
    path: 'projets/:id',
    loadComponent: () =>
      import('@shared/a-construire/a-construire-page').then((m) => m.AConstruirePage),
    title: 'Fiche projet',
    data: { heading: 'Fiche projet' },
  },
];
