import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/**
 * Toute page du Portail exige une connexion : sans jeton valide, départ vers bsf-auth. Si bsf-auth est
 * injoignable, la page « service indisponible » le dit au lieu de rester bloquée sans rien afficher.
 */
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  if (auth.isLoggedIn()) {
    return true;
  }
  if (auth.unavailable()) {
    return inject(Router).parseUrl('/service-indisponible');
  }
  auth.login(state.url);
  return false;
};
