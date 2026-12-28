import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  RouterStateSnapshot,
  UrlTree,
  provideRouter,
} from '@angular/router';
import { authGuard } from './auth.guard';
import { AuthService } from './auth.service';

describe('authGuard', () => {
  function run(loggedIn: boolean, unavailable = false) {
    const auth = {
      isLoggedIn: vi.fn(() => loggedIn),
      unavailable: vi.fn(() => unavailable),
      login: vi.fn(),
    };
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: auth }],
    });
    const result = TestBed.runInInjectionContext(() =>
      authGuard({} as ActivatedRouteSnapshot, { url: '/projets' } as RouterStateSnapshot),
    );
    return { result, auth };
  }

  it('laisse passer un utilisateur connecté', () => {
    const { result, auth } = run(true);
    expect(result).toBe(true);
    expect(auth.login).not.toHaveBeenCalled();
  });

  it('envoie un visiteur vers bsf-auth en retenant la page demandée', () => {
    const { result, auth } = run(false);
    expect(result).toBe(false);
    expect(auth.login).toHaveBeenCalledWith('/projets');
  });

  it('affiche « service indisponible » si bsf-auth est injoignable, sans tenter la connexion', () => {
    const { result, auth } = run(false, true);
    expect(result).toBeInstanceOf(UrlTree);
    expect(String(result)).toBe('/service-indisponible');
    expect(auth.login).not.toHaveBeenCalled();
  });
});
