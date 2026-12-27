import { Component, computed, input } from '@angular/core';

export type ScreenStateKind =
  'vide' | 'aucun-resultat' | 'chargement' | 'erreur' | 'acces-refuse' | 'introuvable';

let nextId = 0;

/**
 * « État d'écran » (Figma 18:40) : remplace le contenu quand il n'y a rien à montrer. Le texte se place entre les
 * balises ; un bouton ou un lien facultatif porte l'attribut `action`.
 */
@Component({
  selector: 'app-screen-state',
  templateUrl: './screen-state.html',
  styleUrl: './screen-state.scss',
})
export class ScreenState {
  readonly kind = input.required<ScreenStateKind>();
  readonly title = input.required<string>();

  protected readonly titleId = `etat-${nextId++}`;

  /** Une attente et une erreur s'annoncent ; un écran vide se lit simplement. */
  protected readonly role = computed(() => {
    const kind = this.kind();
    return kind === 'chargement' ? 'status' : kind === 'erreur' ? 'alert' : null;
  });
}
