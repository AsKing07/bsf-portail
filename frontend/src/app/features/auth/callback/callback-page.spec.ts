import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { AuthService } from '@core/auth/auth.service';
import { CallbackPage } from './callback-page';

describe('CallbackPage', () => {
  function setup(loggedIn: boolean) {
    const auth = {
      isLoggedIn: vi.fn(() => loggedIn),
      returnUrl: vi.fn(() => '/projets'),
      login: vi.fn(),
    };
    const router = { navigateByUrl: vi.fn().mockResolvedValue(true) };
    TestBed.configureTestingModule({
      imports: [CallbackPage],
      providers: [
        { provide: AuthService, useValue: auth },
        { provide: Router, useValue: router },
      ],
    });
    const fixture = TestBed.createComponent(CallbackPage);
    fixture.detectChanges();
    return { el: fixture.nativeElement as HTMLElement, auth, router };
  }

  it('renvoie vers la page demandée une fois connecté', () => {
    const { router } = setup(true);
    expect(router.navigateByUrl).toHaveBeenCalledWith('/projets', { replaceUrl: true });
  });

  it('propose de réessayer si la connexion a échoué', () => {
    const { el, auth } = setup(false);
    expect(el.querySelector('[role="alert"] h1')?.textContent).toContain('Connexion impossible');
    el.querySelector<HTMLButtonElement>('button')!.click();
    expect(auth.login).toHaveBeenCalledWith('/');
  });
});
