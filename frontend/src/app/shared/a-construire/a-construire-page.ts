import { Component, input } from '@angular/core';
import { ScreenState } from '@shared/screen-state/screen-state';

/** Page provisoire d'une entrée de menu : à remplacer dans le fichier de routes de la fonctionnalité. */
@Component({
  selector: 'app-a-construire-page',
  imports: [ScreenState],
  templateUrl: './a-construire-page.html',
})
export class AConstruirePage {
  /** Fourni par la route : `data: { heading: 'Mes sujets' }`. */
  readonly heading = input.required<string>();
}
