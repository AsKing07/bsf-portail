import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { OAuthService } from 'angular-oauth2-oidc';
import { Subject } from 'rxjs';
import { AppConfig } from '@core/config/app-config.model';
import { AppConfigService } from '@core/config/app-config.service';
import { buildAuthConfig } from './auth.config';
import { AuthService } from './auth.service';

const ISSUER = 'http://localhost:9000';
const PORTAIL_API = 'http://localhost:9001';

function fakeOAuth(loggedIn: boolean, claims: Record<string, unknown> = {}, state = '') {
  return {
    events: new Subject<unknown>(),
    state,
    configure: vi.fn(),
    loadDiscoveryDocument: vi.fn().mockResolvedValue({}),
    tryLogin: vi.fn().mockResolvedValue(true),
    hasValidAccessToken: vi.fn(() => loggedIn),
    hasValidIdToken: vi.fn(() => loggedIn),
    getIdentityClaims: vi.fn(() => claims),
    initCodeFlow: vi.fn(),
    getAccessTokenExpiration: vi.fn(() => 0),
  };
}

function setup(
  oauth: ReturnType<typeof fakeOAuth>,
  config: AppConfig | null = { authIssuer: ISSUER, portailApi: PORTAIL_API },
): AuthService {
  TestBed.configureTestingModule({
    providers: [
      { provide: OAuthService, useValue: oauth },
      { provide: AppConfigService, useValue: { config: signal(config) } },
    ],
  });
  return TestBed.inject(AuthService);
}

describe('AuthService', () => {
  beforeEach(() => vi.spyOn(console, 'error').mockImplementation(() => undefined));

  it('se configure sur le bsf-auth de config.json, en flux « code » avec le client du Portail', async () => {
    const oauth = fakeOAuth(false);
    const service = setup(oauth, {
      authIssuer: 'https://auth.exemple.test',
      portailApi: PORTAIL_API,
    });
    await service.init();
    const config = oauth.configure.mock.calls[0][0];
    expect(config).toEqual(buildAuthConfig('https://auth.exemple.test'));
    expect(config.issuer).toBe('https://auth.exemple.test');
    expect(config.responseType).toBe('code');
    expect(config.clientId).toBe('portail-dev');
    expect(config.scope).toContain('openid');
    expect(oauth.loadDiscoveryDocument).toHaveBeenCalled();
    expect(oauth.tryLogin).toHaveBeenCalled();
    expect(service.unavailable()).toBe(false);
  });

  it("lit l'utilisateur dans l'id_token une fois connecté", async () => {
    const service = setup(
      fakeOAuth(true, {
        sub: '0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c',
        email: 'alice.martin@exemple.test',
        given_name: 'Alice',
        family_name: 'Martin',
        roles: ['ALTERNANT'],
      }),
    );
    await service.init();
    expect(service.user()).toEqual({
      id: '0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c',
      email: 'alice.martin@exemple.test',
      firstName: 'Alice',
      lastName: 'Martin',
      roles: ['ALTERNANT'],
    });
  });

  it('se déclare indisponible si bsf-auth ne répond pas, sans planter l’application', async () => {
    const oauth = fakeOAuth(false);
    oauth.loadDiscoveryDocument.mockRejectedValue(new Error('injoignable'));
    const service = setup(oauth);
    await expect(service.init()).resolves.toBeUndefined();
    expect(service.unavailable()).toBe(true);
    expect(service.user()).toBeNull();
  });

  it('se déclare indisponible sans configuration valide, sans appeler bsf-auth', async () => {
    const oauth = fakeOAuth(false);
    const service = setup(oauth, null);
    await service.init();
    expect(service.unavailable()).toBe(true);
    expect(oauth.configure).not.toHaveBeenCalled();
    expect(oauth.loadDiscoveryDocument).not.toHaveBeenCalled();
  });

  it('reste simplement déconnecté si le code de retour est refusé', async () => {
    const oauth = fakeOAuth(false);
    oauth.tryLogin.mockRejectedValue(new Error('code invalide'));
    const service = setup(oauth);
    await service.init();
    expect(service.unavailable()).toBe(false);
    expect(service.user()).toBeNull();
  });

  it('ne renvoie après connexion que vers une page du Portail', () => {
    expect(setup(fakeOAuth(true, {}, '%2Fprojets%3Fpage%3D2')).returnUrl()).toBe('/projets?page=2');
    TestBed.resetTestingModule();
    expect(setup(fakeOAuth(true, {}, 'https%3A%2F%2Fpirate.exemple.test')).returnUrl()).toBe('/');
    TestBed.resetTestingModule();
    expect(setup(fakeOAuth(true, {}, '%2F%2Fpirate.exemple.test')).returnUrl()).toBe('/');
  });

  it('dit si un rôle est détenu', async () => {
    const service = setup(fakeOAuth(true, { roles: ['PORTEUR', 'REFERENT_M2I'] }));
    await service.init();
    expect(service.hasRole('PORTEUR')).toBe(true);
    expect(service.hasRole('ALTERNANT', 'REFERENT_M2I')).toBe(true);
    expect(service.hasRole('ADMINISTRATEUR')).toBe(false);
  });

  it('signale un jeton qui expire bientôt, sauf s’il vient d’être émis', async () => {
    const minutes = (n: number) => Date.now() + n * 60_000;
    const oldToken = fakeOAuth(true, { iat: Math.floor(minutes(-20) / 1000) });
    const service = setup(oldToken);
    await service.init();
    oldToken.getAccessTokenExpiration.mockReturnValue(minutes(10));
    expect(service.expiresWithin(15)).toBe(true);
    oldToken.getAccessTokenExpiration.mockReturnValue(minutes(20));
    expect(service.expiresWithin(15)).toBe(false);

    TestBed.resetTestingModule();
    const newToken = fakeOAuth(true, { iat: Math.floor(Date.now() / 1000) });
    newToken.getAccessTokenExpiration.mockReturnValue(minutes(5));
    const fresh = setup(newToken);
    await fresh.init();
    expect(fresh.expiresWithin(15)).toBe(false); // sinon, boucle sans fin entre le Portail et bsf-auth
  });
});
