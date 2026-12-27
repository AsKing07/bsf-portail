import { Routes } from '@angular/router';
import { freshSessionGuard } from '@core/auth/fresh-session.guard';
import { roleGuard } from '@core/auth/role.guard';

/** Lot 1 — le porteur et ses sujets, le sponsor et ceux qu'il soutient. */
export const sujetsRoutes: Routes = [
  {
    // BSF-68
    path: 'sujets',
    canActivate: [roleGuard('PORTEUR')],
    loadComponent: () =>
      import('@shared/a-construire/a-construire-page').then((m) => m.AConstruirePage),
    title: 'Mes sujets',
    data: { heading: 'Mes sujets' },
  },
  {
    // BSF-12
    path: 'sujets/nouveau',
    canActivate: [roleGuard('PORTEUR'), freshSessionGuard],
    loadComponent: () =>
      import('@shared/a-construire/a-construire-page').then((m) => m.AConstruirePage),
    title: 'Déposer un sujet',
    data: { heading: 'Déposer un sujet' },
  },
  {
    // BSF-58
    path: 'soutiens',
    canActivate: [roleGuard('EXPERT')],
    loadComponent: () =>
      import('@shared/a-construire/a-construire-page').then((m) => m.AConstruirePage),
    title: 'Ce que je soutiens',
    data: { heading: 'Ce que je soutiens' },
  },
];
