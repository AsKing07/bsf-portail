import { Directive, inject } from '@angular/core';
import { Field } from './field';

/** Relie un `input`, `textarea` ou `select` au libellé, à l'aide et à l'erreur de son `app-field`. */
@Directive({
  selector: 'input[appFieldControl], textarea[appFieldControl], select[appFieldControl]',
  host: {
    class: 'saisie',
    '[id]': 'field.id',
    '[attr.aria-required]': 'field.required() || null',
    '[attr.aria-invalid]': 'field.error() ? true : null',
    '[attr.aria-describedby]': 'field.describedBy()',
  },
})
export class FieldControl {
  protected readonly field = inject(Field);
}
