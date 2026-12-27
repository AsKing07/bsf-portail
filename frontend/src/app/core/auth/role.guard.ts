import { inject } from '@angular/core';
import { CanActivateFn, RedirectCommand, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { RoleCode } from './roles';

/**
 * Réserve une page à certains rôles : `canActivate: [authGuard, roleGuard('PORTEUR')]`. C'est un confort d'affichage :
 * le vrai contrôle est celui de l'API.
 */
export function roleGuard(...roles: RoleCode[]): CanActivateFn {
  return () => {
    const router = inject(Router);
    return (
      inject(AuthService).hasRole(...roles) ||
      // L'adresse demandée reste affichée : on comprend quelle page est refusée.
      new RedirectCommand(router.parseUrl('/acces-refuse'), { skipLocationChange: true })
    );
  };
}
