import { Routes } from '@angular/router';
import { roleGuard } from '@core/auth/role.guard';

/** Lot 2 — les décisions de la responsable pédagogique. */
export const qualificationRoutes: Routes = [
  {
    // BSF-69, puis BSF-14 pour la fiche d'un sujet
    path: 'qualification',
    canActivate: [roleGuard('RESPONSABLE_PEDAGOGIQUE')],
    loadComponent: () =>
      import('@shared/a-construire/a-construire-page').then((m) => m.AConstruirePage),
    title: 'File de qualification',
    data: { heading: 'File de qualification' },
  },
  {
    // BSF-15
    path: 'orientation',
    canActivate: [roleGuard('RESPONSABLE_PEDAGOGIQUE')],
    loadComponent: () =>
      import('@shared/a-construire/a-construire-page').then((m) => m.AConstruirePage),
    title: 'Sujets à orienter',
    data: { heading: 'Sujets à orienter' },
  },
];
