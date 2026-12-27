import { navigationFor } from './navigation';

const titles = (roles: string[]) => navigationFor(roles).map((s) => s.title);
const links = (roles: string[]) =>
  navigationFor(roles).flatMap((s) => s.entries.map((e) => e.link));

describe('navigationFor', () => {
  it('donne une section par rôle détenu', () => {
    expect(titles(['PORTEUR'])).toEqual(['Mes sujets']);
    expect(titles(['ADMINISTRATEUR'])).toEqual(['Administration']);
    expect(titles(['RESPONSABLE_PEDAGOGIQUE', 'PORTEUR'])).toEqual([
      'Mes sujets',
      'Qualification et pilotage',
    ]);
  });

  it('nomme le cadre du référent, et n’affiche qu’une section pour les deux cadres', () => {
    expect(titles(['REFERENT_M2I'])).toEqual(['Mon cadre — M2I']);
    expect(titles(['REFERENT_M2I', 'REFERENT_MAALSI'])).toEqual(['Mon cadre — M2I et MAALSI']);
  });

  it('n’affiche jamais deux fois la même entrée', () => {
    const shared = { label: 'Projets', link: '/projets' };
    const sections = navigationFor(
      ['PORTEUR', 'EXPERT'],
      [
        { title: 'A', roles: ['PORTEUR'], entries: [shared] },
        { title: 'B', roles: ['EXPERT'], entries: [shared] },
      ],
    );
    expect(sections.map((s) => s.title)).toEqual(['A']);
  });

  it('ne montre rien sans rôle, ou avec un rôle inconnu', () => {
    expect(navigationFor([])).toEqual([]);
    expect(links(['NOUVEAU_ROLE'])).toEqual([]);
  });
});
