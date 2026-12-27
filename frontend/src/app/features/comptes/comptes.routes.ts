import { Routes } from '@angular/router';
import { roleGuard } from '@core/auth/role.guard';

/** Lot 4 — l'administration des comptes et des entités. L'API est celle de bsf-auth. */
export const comptesRoutes: Routes = [
  {
    // BSF-22, puis BSF-20 pour la création
    path: 'administration/comptes',
    canActivate: [roleGuard('ADMINISTRATEUR')],
    loadComponent: () =>
      import('@shared/a-construire/a-construire-page').then((m) => m.AConstruirePage),
    title: 'Comptes',
    data: { heading: 'Comptes' },
  },
  {
    // BSF-98
    path: 'administration/entites',
    canActivate: [roleGuard('ADMINISTRATEUR')],
    loadComponent: () =>
      import('@shared/a-construire/a-construire-page').then((m) => m.AConstruirePage),
    title: 'Entités',
    data: { heading: 'Entités' },
  },
];
