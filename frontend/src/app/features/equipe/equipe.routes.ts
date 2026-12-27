import { Routes } from '@angular/router';
import { roleGuard } from '@core/auth/role.guard';

/** Lot 5 — l'équipe d'un projet. Pas d'entrée de menu : on y arrive depuis la fiche projet. */
export const equipeRoutes: Routes = [
  {
    // BSF-17, puis BSF-18
    path: 'projets/:id/equipe',
    canActivate: [roleGuard('REFERENT_M2I', 'REFERENT_MAALSI')],
    loadComponent: () =>
      import('@shared/a-construire/a-construire-page').then((m) => m.AConstruirePage),
    title: 'Équipe du projet',
    data: { heading: 'Équipe du projet' },
  },
];
