import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { AuthService } from '@core/auth/auth.service';
import { NAVIGATION } from './navigation';
import { SideNav } from './side-nav';
import { routes } from '../../../app.routes';

@Component({ template: '' })
class Blank {}

async function render(roles: string[], url = '/') {
  TestBed.configureTestingModule({
    imports: [SideNav],
    providers: [
      { provide: AuthService, useValue: { user: signal({ roles }) } },
      provideRouter([{ path: '**', component: Blank }]),
    ],
  });
  const fixture = TestBed.createComponent(SideNav);
  await TestBed.inject(Router).navigateByUrl(url);
  await fixture.whenStable();
  return fixture.nativeElement as HTMLElement;
}
const active = (el: HTMLElement) =>
  [...el.querySelectorAll('a[aria-current="page"]')].map((a) => a.textContent?.trim());

describe('SideNav', () => {
  it('marque une seule entrée active, la plus précise', async () => {
    expect(active(await render(['PORTEUR'], '/sujets/nouveau'))).toEqual(['Déposer un sujet']);
    TestBed.resetTestingModule();
    expect(active(await render(['PORTEUR'], '/sujets'))).toEqual(['Mes sujets']);
    TestBed.resetTestingModule();
    expect(active(await render(['REFERENT_M2I'], '/projets/42'))).toEqual(['Projets de mon cadre']);
  });

  it('disparaît quand aucun rôle n’ouvre de page', async () => {
    expect((await render([])).querySelector('nav')).toBeNull();
  });

  it('chaque entrée du menu a une route réservée aux mêmes personnes', () => {
    const children = routes.find((r) => r.canActivateChild)!.children!;
    for (const entry of NAVIGATION.flatMap((s) => s.entries)) {
      const route = children.find((r) => `/${r.path}` === entry.link);
      expect(route, `route manquante pour ${entry.link}`).toBeDefined();
      expect(route!.canActivate?.length, `${entry.link} sans roleGuard`).toBeGreaterThan(0);
    }
  });
});
