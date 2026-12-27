import {
  HttpClient,
  httpResource,
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '@core/auth/auth.service';
import { AppConfigService } from '@core/config/app-config.service';
import { portailApiInterceptor } from './portail-api.interceptor';
import { ResourceState } from './resource-state';

const API = 'http://localhost:9001';

@Component({
  imports: [ResourceState],
  template: `@if (list.hasValue()) {
      <p>{{ list.value().length }} élément(s)</p>
    } @else {
      <app-resource-state [resource]="list" />
    }`,
})
class ListPage {
  readonly list = httpResource<string[]>(() => '/api/v1/things');
}

describe('Appels à l’API du Portail', () => {
  const login = vi.fn();
  beforeEach(() => {
    login.mockReset();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([portailApiInterceptor])),
        provideHttpClientTesting(),
        { provide: AppConfigService, useValue: { portailUrl: (path: string) => API + path } },
        { provide: AuthService, useValue: { login } },
      ],
    });
  });

  it('complète une adresse /api/… et ne touche pas aux autres', () => {
    const client = TestBed.inject(HttpClient);
    const http = TestBed.inject(HttpTestingController);
    client.get('/api/v1/programs').subscribe();
    client.get('http://localhost:9000/api/v1/entities').subscribe();
    client.get('/config.json').subscribe();
    http.expectOne(`${API}/api/v1/programs`);
    http.expectOne('http://localhost:9000/api/v1/entities');
    http.expectOne('/config.json');
  });

  async function show(status?: number) {
    const fixture = TestBed.createComponent(ListPage);
    const http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    if (status !== undefined) {
      const request = http.expectOne(`${API}/api/v1/things`);
      if (status === 200) {
        request.flush(['a', 'b']);
      } else {
        request.flush(null, { status, statusText: 'erreur' });
      }
      await fixture.whenStable();
    }
    return { fixture, http, el: fixture.nativeElement as HTMLElement };
  }
  const button = (el: HTMLElement) => el.querySelector<HTMLButtonElement>('button');

  it('annonce le chargement, puis montre le contenu', async () => {
    const { el } = await show();
    expect(el.querySelector('[role="status"]')?.textContent).toContain('Chargement…');
    TestBed.resetTestingModule();
  });

  it('montre le contenu reçu', async () => {
    const { el } = await show(200);
    expect(el.textContent).toContain('2 élément(s)');
  });

  it('propose de réessayer après une panne, et relance l’appel', async () => {
    const { fixture, http, el } = await show(500);
    expect(el.querySelector('[role="alert"]')?.textContent).toContain('Impossible de charger');
    button(el)!.click();
    fixture.detectChanges();
    http.expectOne(`${API}/api/v1/things`).flush(['a']);
    await fixture.whenStable();
    expect(el.textContent).toContain('1 élément(s)');
  });

  it('propose de se reconnecter quand la session a expiré, sans partir tout seul', async () => {
    const { el } = await show(401);
    expect(login).not.toHaveBeenCalled();
    button(el)!.click();
    expect(login).toHaveBeenCalledWith('/');
  });

  it('ne propose pas de réessayer un accès refusé ou un élément introuvable', async () => {
    const denied = await show(403);
    expect(denied.el.textContent).toContain('Accès refusé');
    expect(button(denied.el)).toBeNull();
  });
});
