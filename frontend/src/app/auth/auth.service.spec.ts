import { TestBed } from '@angular/core/testing';
import { OAuthService } from 'angular-oauth2-oidc';
import { Subject } from 'rxjs';
import { authConfig } from './auth.config';
import { AuthService } from './auth.service';

function fakeOAuth(loggedIn: boolean, claims: Record<string, unknown> = {}, state = '') {
  return {
    events: new Subject<unknown>(),
    state,
    configure: vi.fn(),
    loadDiscoveryDocumentAndTryLogin: vi.fn().mockResolvedValue(true),
    hasValidAccessToken: vi.fn(() => loggedIn),
    hasValidIdToken: vi.fn(() => loggedIn),
    getIdentityClaims: vi.fn(() => claims),
    initCodeFlow: vi.fn(),
  };
}

function setup(oauth: ReturnType<typeof fakeOAuth>): AuthService {
  TestBed.configureTestingModule({ providers: [{ provide: OAuthService, useValue: oauth }] });
  return TestBed.inject(AuthService);
}

describe('AuthService', () => {
  it('se configure sur bsf-auth en flux « code » avec le client du Portail', async () => {
    const oauth = fakeOAuth(false);
    await setup(oauth).init();
    expect(oauth.configure).toHaveBeenCalledWith(authConfig);
    expect(authConfig.responseType).toBe('code');
    expect(authConfig.clientId).toBe('portail-dev');
    expect(authConfig.scope).toContain('openid');
    expect(oauth.loadDiscoveryDocumentAndTryLogin).toHaveBeenCalled();
  });

  it("lit l'utilisateur dans l'id_token une fois connecté", async () => {
    const service = setup(fakeOAuth(true, {
      sub: '0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c', email: 'alice.martin@exemple.test',
      given_name: 'Alice', family_name: 'Martin', roles: ['ALTERNANT'],
    }));
    await service.init();
    expect(service.user()).toEqual({
      id: '0b6f1c2a-4d3e-4f5a-8b6c-7d8e9f0a1b2c', email: 'alice.martin@exemple.test',
      firstName: 'Alice', lastName: 'Martin', roles: ['ALTERNANT'],
    });
  });

  it("reste déconnecté si bsf-auth ne répond pas, sans planter l'application", async () => {
    const oauth = fakeOAuth(false);
    oauth.loadDiscoveryDocumentAndTryLogin.mockRejectedValue(new Error('injoignable'));
    const service = setup(oauth);
    await expect(service.init()).resolves.toBeUndefined();
    expect(service.user()).toBeNull();
  });

  it('ne renvoie après connexion que vers une page du Portail', () => {
    expect(setup(fakeOAuth(true, {}, '%2Fprojets%3Fpage%3D2')).returnUrl()).toBe('/projets?page=2');
    TestBed.resetTestingModule();
    expect(setup(fakeOAuth(true, {}, 'https%3A%2F%2Fpirate.exemple.test')).returnUrl()).toBe('/');
    TestBed.resetTestingModule();
    expect(setup(fakeOAuth(true, {}, '%2F%2Fpirate.exemple.test')).returnUrl()).toBe('/');
  });
});
