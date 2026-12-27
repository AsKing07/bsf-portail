import { Component, computed, input } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { AbstractControl, Validators } from '@angular/forms';
import { map, startWith, switchMap } from 'rxjs';
import { errorMessage } from './field-errors';

let nextId = 0;

/**
 * Libellé, aide et message d'erreur d'un champ (Figma 10:63, 11:42, 11:92). Le champ lui-même reste un élément HTML
 * ordinaire, placé à l'intérieur avec l'attribut `appFieldControl` :
 *
 * ```html
 * <app-field label="Titre" hint="200 caractères au plus" [control]="form.controls.title">
 *   <input appFieldControl formControlName="title" />
 * </app-field>
 * ```
 */
@Component({
  selector: 'app-field',
  templateUrl: './field.html',
  styleUrl: './field.scss',
})
export class Field {
  readonly label = input.required<string>();
  readonly control = input.required<AbstractControl>();
  readonly hint = input('');
  /** Messages propres à ce champ, par nom d'erreur : `{ required: 'Saisissez un titre.' }`. */
  readonly messages = input<Readonly<Record<string, string>>>({});

  readonly id = `champ-${nextId++}`;
  protected readonly hintId = `${this.id}-aide`;
  protected readonly errorId = `${this.id}-erreur`;

  /** État du contrôle : `AbstractControl` n'est pas un signal, on relit donc ses erreurs à chaque événement. */
  private readonly errors = toSignal(
    toObservable(this.control).pipe(
      switchMap((control) =>
        control.events.pipe(
          startWith(null),
          map(() => (control.touched && control.enabled ? control.errors : null)),
        ),
      ),
    ),
    { initialValue: null },
  );

  readonly required = computed(() => this.control().hasValidator(Validators.required));

  /** Affiché seulement une fois le champ quitté, ou après une tentative d'envoi (`form.markAllAsTouched()`). */
  readonly error = computed(() => {
    const errors = this.errors();
    return errors ? errorMessage(errors, this.messages()) : '';
  });

  readonly describedBy = computed(() =>
    this.error() ? this.errorId : this.hint() ? this.hintId : null,
  );
}
