import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '@core/auth/auth.service';
import { CataloguePage } from './catalogue-page';

describe('CataloguePage (page modèle)', () => {
  async function render() {
    TestBed.configureTestingModule({
      imports: [CataloguePage],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: AuthService, useValue: { login: vi.fn() } },
      ],
    });
    const fixture = TestBed.createComponent(CataloguePage);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/v1/programs').flush([
      { code: 'MAALSI', label: 'MAALSI', active: true },
      { code: 'M2I', label: 'M2I Lead Developer', active: true },
    ]);
    await fixture.whenStable();
    return { fixture, http, el: fixture.nativeElement as HTMLElement };
  }

  it('lit les formations et les trie', async () => {
    const { el } = await render();
    expect([...el.querySelectorAll('tbody td:first-child')].map((c) => c.textContent)).toEqual([
      'M2I',
      'MAALSI',
    ]);
  });

  it('n’envoie rien tant que le formulaire est incomplet', async () => {
    const { fixture, http, el } = await render();
    el.querySelector<HTMLButtonElement>('button[type="submit"]')!.click();
    await fixture.whenStable();
    http.expectNone('/api/v1/examples');
    expect(el.querySelectorAll('[aria-invalid="true"]')).toHaveLength(3);
  });

  it('envoie une seule fois, puis affiche le refus du serveur et garde la saisie', async () => {
    const { fixture, http, el } = await render();
    const fill = (selector: string, value: string, event = 'input') => {
      const field = el.querySelector<HTMLInputElement>(selector)!;
      field.value = value;
      field.dispatchEvent(new Event(event));
    };
    fill('input', 'Refonte');
    fill('textarea', 'Aucun suivi.');
    fill('select', 'M2I', 'change');
    const submit = el.querySelector<HTMLButtonElement>('button[type="submit"]')!;
    submit.click();
    submit.click();
    http
      .expectOne('/api/v1/examples')
      .flush({ message: 'Déjà déposé.' }, { status: 409, statusText: 'Conflict' });
    await fixture.whenStable();
    expect(el.querySelector('form [role="alert"]')?.textContent).toContain('Déjà déposé.');
    expect(el.querySelector<HTMLInputElement>('input')!.value).toBe('Refonte');
  });
});
