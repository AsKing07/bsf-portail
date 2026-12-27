import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Message } from './message/message';
import { Pagination, pageEntries } from './pagination/pagination';
import { ScreenState, ScreenStateKind } from './screen-state/screen-state';
import { Sort, SortHeader } from './sort-header/sort-header';
import { STATUSES, statusDisplay } from './status-badge/status';
import { StatusBadge } from './status-badge/status-badge';
import { Steps } from './steps/steps';

@Component({
  imports: [Message, Pagination, ScreenState, SortHeader, StatusBadge, Steps],
  template: `
    <app-message kind="erreur">Refusé.</app-message>
    <app-message kind="succes">Enregistré.</app-message>
    <app-status-badge object="sujet" [status]="status()" />
    <app-steps [labels]="['Un', 'Deux', 'Trois']" [current]="2" />
    <app-pagination [total]="143" [(page)]="page" />
    <app-screen-state [kind]="kind()" title="Titre">Texte</app-screen-state>
    <table>
      <tr>
        <th appSortHeader="date" [(sort)]="sort">Date</th>
        <th appSortHeader="title" [(sort)]="sort">Titre</th>
      </tr>
    </table>
  `,
})
class Host {
  readonly status = signal('AJOURNE');
  readonly page = signal(1);
  readonly kind = signal<ScreenStateKind>('vide');
  readonly sort = signal<Sort>({ key: 'date', direction: 'asc' });
}

describe('Composants communs', () => {
  async function render() {
    const fixture = TestBed.createComponent(Host);
    await fixture.whenStable();
    return { fixture, host: fixture.componentInstance, el: fixture.nativeElement as HTMLElement };
  }

  it('un message écrit son type et s’annonce', async () => {
    const { el } = await render();
    expect(el.querySelector('app-message[role="alert"]')?.textContent).toContain(
      'Erreur : Refusé.',
    );
    expect(el.querySelector('app-message[role="status"]')?.textContent).toContain(
      'Succès : Enregistré.',
    );
  });

  it('un badge écrit le statut en français, et montre un code inconnu tel quel', async () => {
    const { fixture, host, el } = await render();
    expect(el.querySelector('app-status-badge')?.textContent?.trim()).toBe('Ajourné');
    host.status.set('NOUVEAU');
    await fixture.whenStable();
    expect(el.querySelector('app-status-badge')?.textContent?.trim()).toBe('NOUVEAU');
  });

  it('connaît tous les statuts de la base, avec une icône chacun', () => {
    expect(Object.keys(STATUSES.sujet).sort()).toEqual([
      'AJOURNE',
      'COMPLEMENT_DEMANDE',
      'DEPOSE',
      'ORIENTE',
      'PREQUALIFIE',
      'REFUSE',
    ]);
    expect(Object.keys(STATUSES.projet).sort()).toEqual([
      'ABANDONNE',
      'CADRE',
      'CAPITALISE',
      'EN_COURS',
      'EQUIPE_AFFECTEE',
      'TERMINE',
    ]);
    expect(Object.keys(STATUSES.livrable).sort()).toEqual(['DEPOSE', 'REFUSE', 'VALIDE']);
    for (const group of Object.values(STATUSES)) {
      expect(Object.values(group).every((s) => s.icon !== '')).toBe(true);
    }
    expect(statusDisplay('sujet', 'toString').label).toBe('toString');
  });

  it('les étapes désignent celle en cours', async () => {
    const { el } = await render();
    expect(el.querySelector('[aria-current="step"]')?.textContent).toContain('Deux');
    expect(el.querySelector('app-steps li')?.textContent).toContain('(terminée)');
  });

  it('la pagination change de page et s’arrête aux bornes', async () => {
    const { fixture, host, el } = await render();
    const button = (name: string) => el.querySelector<HTMLButtonElement>(`[aria-label="${name}"]`)!;
    expect(el.querySelector('.resume')?.textContent).toBe('1–20 sur 143');
    expect(button('Page précédente').disabled).toBe(true);
    button('Page 8').click();
    await fixture.whenStable();
    expect(host.page()).toBe(8);
    expect(el.querySelector('.resume')?.textContent).toBe('141–143 sur 143');
    expect(button('Page suivante').disabled).toBe(true);
    expect(button('Page 8').getAttribute('aria-current')).toBe('page');
  });

  it('résume les pages sans trou inutile', () => {
    expect(pageEntries(1, 1)).toEqual([1]);
    expect(pageEntries(2, 8)).toEqual([1, 2, 3, null, 8]);
    expect(pageEntries(4, 8)).toEqual([1, 2, 3, 4, 5, null, 8]);
    expect(pageEntries(5, 9)).toEqual([1, null, 4, 5, 6, null, 9]);
  });

  it('un en-tête trie, inverse, et l’annonce', async () => {
    const { fixture, host, el } = await render();
    const [date, title] = [...el.querySelectorAll('th')];
    expect(date.getAttribute('aria-sort')).toBe('ascending');
    expect(title.getAttribute('aria-sort')).toBe('none');
    date.querySelector('button')!.click();
    await fixture.whenStable();
    expect(host.sort()).toEqual({ key: 'date', direction: 'desc' });
    title.querySelector('button')!.click();
    await fixture.whenStable();
    expect(host.sort()).toEqual({ key: 'title', direction: 'asc' });
    expect(date.getAttribute('aria-sort')).toBe('none');
  });

  it('un état d’écran s’annonce seulement pour une attente ou une erreur', async () => {
    const { fixture, host, el } = await render();
    const section = el.querySelector('app-screen-state section')!;
    expect(section.getAttribute('role')).toBeNull();
    host.kind.set('chargement');
    await fixture.whenStable();
    expect(section.getAttribute('role')).toBe('status');
    host.kind.set('erreur');
    await fixture.whenStable();
    expect(section.getAttribute('role')).toBe('alert');
  });
});
