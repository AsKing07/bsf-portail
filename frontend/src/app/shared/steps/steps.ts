import { Component, input } from '@angular/core';

/** « Parcours / Étape » (Figma 2024:29) : avancement d'un formulaire en plusieurs étapes. */
@Component({
  selector: 'app-steps',
  templateUrl: './steps.html',
  styleUrl: './steps.scss',
})
export class Steps {
  readonly labels = input.required<readonly string[]>();
  /** Étape en cours, à partir de 1. */
  readonly current = input.required<number>();
}
