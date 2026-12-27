import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';
import { AuthService } from '@core/auth/auth.service';
import { CurrentUser } from '@core/auth/current-user.model';

describe('App (gabarit)', () => {
  const user = signal<CurrentUser | null>(null);

  beforeEach(async () => {
    user.set(null);
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), { provide: AuthService, useValue: { user } }],
    }).compileComponents();
  });

  it('affiche la marque, le contenu et le pied de page', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('header')?.textContent).toContain('Portail B-School Factory');
    expect(el.querySelector('main#contenu')).not.toBeNull();
    expect(el.querySelector('nav')).toBeNull();
    expect(el.querySelector('footer')?.textContent).toContain('Mentions légales');
  });

  it("n'affiche ni utilisateur ni bandeau de rôle tant que personne n'est connecté", async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('.utilisateur')).toBeNull();
    expect(el.querySelector('.bandeau')).toBeNull();
  });

  it("affiche l'utilisateur connecté, ses initiales et ses rôles en français", async () => {
    user.set({
      id: 'x',
      email: 'fanny.moreau@exemple.test',
      firstName: 'Fanny',
      lastName: 'Moreau',
      roles: ['RESPONSABLE_PEDAGOGIQUE', 'PORTEUR'],
    });
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('.utilisateur')?.textContent).toContain('Fanny Moreau');
    expect(el.querySelector('.pastille')?.textContent?.trim()).toBe('FM');
    expect(el.querySelector('.bandeau')?.textContent).toContain(
      'Responsable pédagogique, Porteur de sujet',
    );
    expect(el.querySelector('nav')?.textContent).toContain('File de qualification');
  });
});
