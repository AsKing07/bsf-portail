import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AppConfigService, CONFIG_URL, parseConfig } from './app-config.service';

describe('AppConfigService', () => {
  let service: AppConfigService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(AppConfigService);
    http = TestBed.inject(HttpTestingController);
  });

  async function load(respond: (req: ReturnType<HttpTestingController['expectOne']>) => void) {
    const done = service.load();
    respond(http.expectOne(CONFIG_URL));
    await done;
  }

  it('lit l’adresse de bsf-auth dans config.json', async () => {
    await load((req) => req.flush({ authIssuer: 'https://auth.exemple.test' }));
    expect(service.config()).toEqual({ authIssuer: 'https://auth.exemple.test' });
  });

  it('reste sans configuration si le fichier est absent, sans planter', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => undefined);
    await load((req) => req.flush('introuvable', { status: 404, statusText: 'Not Found' }));
    expect(service.config()).toBeNull();
  });

  it('ajoute le jeton aux API de bsf-auth et du Portail, jamais à une API tierce', async () => {
    await load((req) => req.flush({ authIssuer: 'https://auth.exemple.test' }));
    expect(service.sendsAccessTokenTo('https://auth.exemple.test/api/v1/users')).toBe(true);
    expect(service.sendsAccessTokenTo('/api/projets')).toBe(true);
    expect(service.sendsAccessTokenTo('https://auth.exemple.test/oauth2/token')).toBe(false);
    expect(service.sendsAccessTokenTo('https://autre.exemple.test/api/x')).toBe(false);
  });
});

describe('parseConfig', () => {
  it('refuse une adresse absente, relative ou terminée par une barre', () => {
    expect(() => parseConfig({})).toThrow();
    expect(() => parseConfig(null)).toThrow();
    expect(() => parseConfig({ authIssuer: 'localhost:9000' })).toThrow();
    expect(() => parseConfig({ authIssuer: 'http://localhost:9000/' })).toThrow();
    expect(parseConfig({ authIssuer: 'http://localhost:9000' })).toEqual({ authIssuer: 'http://localhost:9000' });
  });
});
