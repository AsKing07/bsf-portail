import { Location } from '@angular/common';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { AuthService } from './auth.service';
import { freshSessionGuard } from './fresh-session.guard';
import { roleGuard } from './role.guard';

@Component({ template: 'page réservée' })
class ReservedPage {}
@Component({ template: 'accès refusé' })
class DeniedPage {}

async function open(auth: Partial<AuthService>) {
  TestBed.configureTestingModule({
    providers: [
      { provide: AuthService, useValue: auth },
      provideRouter([
        {
          path: 'sujets',
          component: ReservedPage,
          canActivate: [roleGuard('PORTEUR'), freshSessionGuard],
        },
        { path: 'acces-refuse', component: DeniedPage },
      ]),
    ],
  });
  const harness = await RouterTestingHarness.create();
  await harness.navigateByUrl('/sujets').catch(() => null);
  return { text: harness.routeNativeElement?.textContent, url: TestBed.inject(Location).path() };
}

describe('roleGuard et freshSessionGuard', () => {
  it('ouvre la page à qui détient le rôle', async () => {
    const { text } = await open({ hasRole: () => true, expiresWithin: () => false });
    expect(text).toBe('page réservée');
  });

  it('affiche « accès refusé » sans changer l’adresse', async () => {
    const { text, url } = await open({ hasRole: () => false, expiresWithin: () => false });
    expect(text).toBe('accès refusé');
    expect(url).not.toContain('acces-refuse');
  });

  it('renouvelle la session avant un formulaire, et revient sur lui', async () => {
    const login = vi.fn();
    const { text } = await open({ hasRole: () => true, expiresWithin: () => true, login });
    expect(login).toHaveBeenCalledWith('/sujets');
    expect(text).not.toBe('page réservée');
  });
});
