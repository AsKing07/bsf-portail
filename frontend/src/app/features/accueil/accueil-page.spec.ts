import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '@core/auth/auth.service';
import { CurrentUser } from '@core/auth/current-user.model';
import { AccueilPage } from './accueil-page';

describe('AccueilPage', () => {
  it("accueille l'utilisateur et affiche ses rôles en français", () => {
    const user = signal<CurrentUser | null>({
      id: 'x',
      email: 'david.leroy@exemple.test',
      firstName: 'David',
      lastName: 'Leroy',
      roles: ['REFERENT_M2I'],
    });
    TestBed.configureTestingModule({
      imports: [AccueilPage],
      providers: [{ provide: AuthService, useValue: { user } }],
    });
    const fixture = TestBed.createComponent(AccueilPage);
    fixture.detectChanges();
    const el = fixture.nativeElement as HTMLElement;
    expect(el.querySelector('h1')?.textContent).toContain('Bonjour David');
    expect(el.querySelector('.carte')?.textContent).toContain('Référent M2I');
    expect(el.querySelector('.carte dt:nth-of-type(2)')?.textContent).toBe('Rôle');
  });
});
