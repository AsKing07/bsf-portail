import { inject } from '@angular/core';
import { CanActivateFn } from '@angular/router';
import { AuthService } from './auth.service';

/** Durée de saisie garantie à l'ouverture d'un formulaire. */
const MINUTES = 15;

/**
 * À poser sur un écran de saisie. Si le jeton expire bientôt, il est renouvelé avant l'ouverture, par un passage rapide
 * chez bsf-auth : la saisie n'est jamais interrompue au milieu (ADR-003).
 */
export const freshSessionGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  if (auth.expiresWithin(MINUTES)) {
    auth.login(state.url);
    return false;
  }
  return true;
};
