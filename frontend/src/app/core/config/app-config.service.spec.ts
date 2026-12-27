import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AppConfigService, CONFIG_URL, parseConfig } from './app-config.service';

const CONFIG = {
  authIssuer: 'https://auth.exemple.test',
  portailApi: 'https://portail.exemple.test',
};

describe('AppConfigService', () => {
  let service: AppConfigService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AppConfigService);
    http = TestBed.inject(HttpTestingController);
  });

  async function load(respond: (req: ReturnType<HttpTestingController['expectOne']>) => void) {
    const done = service.load();
    respond(http.expectOne(CONFIG_URL));
    await done;
  }

  it('lit les adresses de bsf-auth et du Portail dans config.json', async () => {
    await load((req) => req.flush(CONFIG));
    expect(service.config()).toEqual(CONFIG);
    expect(service.authUrl('/api/v1/entities')).toBe('https://auth.exemple.test/api/v1/entities');
    expect(service.portailUrl('/api/v1/programs')).toBe(
      'https://portail.exemple.test/api/v1/programs',
    );
  });

  it('reste sans configuration si le fichier est absent, sans planter', async () => {
    vi.spyOn(console, 'error').mockImplementation(() => undefined);
    await load((req) => req.flush('introuvable', { status: 404, statusText: 'Not Found' }));
    expect(service.config()).toBeNull();
  });

  it('ajoute le jeton aux API de bsf-auth et du Portail, jamais à une API tierce', async () => {
    await load((req) => req.flush(CONFIG));
    expect(service.sendsAccessTokenTo('https://auth.exemple.test/api/v1/users')).toBe(true);
    expect(service.sendsAccessTokenTo('https://portail.exemple.test/api/v1/programs')).toBe(true);
    expect(service.sendsAccessTokenTo('https://auth.exemple.test/oauth2/token')).toBe(false);
    expect(service.sendsAccessTokenTo('https://autre.exemple.test/api/x')).toBe(false);
    expect(service.sendsAccessTokenTo('https://portail.exemple.test.pirate.test/api/x')).toBe(
      false,
    );
  });
});

describe('parseConfig', () => {
  it('refuse une adresse absente, relative ou terminée par une barre', () => {
    const portailApi = 'http://localhost:9001';
    expect(() => parseConfig({})).toThrow();
    expect(() => parseConfig(null)).toThrow();
    expect(() => parseConfig({ portailApi })).toThrow(/authIssuer/);
    expect(() => parseConfig({ authIssuer: 'http://localhost:9000' })).toThrow(/portailApi/);
    expect(() => parseConfig({ authIssuer: 'localhost:9000', portailApi })).toThrow();
    expect(() => parseConfig({ authIssuer: 'http://localhost:9000/', portailApi })).toThrow();
    expect(parseConfig({ authIssuer: 'http://localhost:9000', portailApi })).toEqual({
      authIssuer: 'http://localhost:9000',
      portailApi,
    });
  });
});
