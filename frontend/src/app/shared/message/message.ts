import { Component, computed, input } from '@angular/core';

export type MessageKind = 'info' | 'succes' | 'avertissement' | 'erreur';

const PREFIX: Readonly<Record<MessageKind, string>> = {
  info: 'Information :',
  succes: 'Succès :',
  avertissement: 'Attention :',
  erreur: 'Erreur :',
};

/** Message dans la page : résultat d'une action, refus du serveur. Annoncé par les lecteurs d'écran. */
@Component({
  selector: 'app-message',
  templateUrl: './message.html',
  styleUrl: './message.scss',
  host: {
    '[attr.role]': "kind() === 'erreur' ? 'alert' : 'status'",
    '[class]': "'message--' + kind()",
  },
})
export class Message {
  readonly kind = input.required<MessageKind>();
  /** Le type est aussi écrit : il ne se lit jamais par la seule couleur. */
  protected readonly prefix = computed(() => PREFIX[this.kind()]);
}
