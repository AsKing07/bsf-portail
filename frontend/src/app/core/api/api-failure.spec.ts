import { HttpErrorResponse } from '@angular/common/http';
import { ApiFailureKind, toApiFailure } from './api-failure';

const failure = (status: number, error: unknown = null) =>
  toApiFailure(new HttpErrorResponse({ status, error }));

describe('toApiFailure', () => {
  it.each<[number, ApiFailureKind]>([
    [0, 'injoignable'],
    [400, 'refus'],
    [401, 'session'],
    [403, 'interdit'],
    [404, 'introuvable'],
    [409, 'refus'],
    [422, 'refus'],
    [500, 'panne'],
    [503, 'panne'],
  ])('%i → %s, avec un message', (status, kind) => {
    expect(failure(status).kind).toBe(kind);
    expect(failure(status).message).not.toBe('');
  });

  it('reprend le message et le code du serveur pour un refus', () => {
    const body = { code: 'ALTERNANT_DEJA_AFFECTE', message: 'Déjà affecté au projet Refonte.' };
    expect(failure(409, body)).toMatchObject(body);
  });

  it('liste les champs refusés, et ignore ce qui n’en est pas', () => {
    const title = { name: 'title', message: 'obligatoire' };
    expect(failure(400, { fields: [title, null, { name: 'x' }, 'x'] }).fields).toEqual([title]);
    expect(failure(400, { fields: 'title' }).fields).toEqual([]);
    expect(failure(409).fields).toEqual([]);
  });

  it('garde notre message pour une panne : celui du serveur n’aiderait pas', () => {
    expect(failure(500, { message: 'NullPointerException' }).message).not.toContain('NullPointer');
  });

  it('supporte une réponse illisible et une erreur qui n’est pas HTTP', () => {
    expect(failure(422, '<html>').message).toContain('refusée');
    expect(toApiFailure(new Error('bug')).kind).toBe('panne');
  });
});
