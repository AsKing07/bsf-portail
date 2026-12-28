import { AbstractControl, FormArray, FormControl, FormGroup } from '@angular/forms';
import { clearServerError, setServerError } from '@shared/field/field-errors';
import { ApiFailure, FieldRefusal } from './api-failure';

/**
 * À appeler au début d'un envoi : fait apparaître les erreurs de saisie, et dit si le formulaire peut partir. Les refus
 * du serveur précédents sont retirés : la correction a pu porter sur un autre champ, c'est à lui de juger à nouveau.
 */
export function readyToSend(form: FormGroup): boolean {
  allControls(form).forEach(clearServerError);
  form.markAllAsTouched();
  return !form.invalid;
}

/**
 * Place chaque refus du serveur sous son champ, retrouvé par son nom. Renvoie l'échec à afficher en haut du
 * formulaire : son message y garde les refus qui n'ont pas trouvé de champ, pour qu'aucun ne se perde.
 */
export function showRefusal(form: FormGroup, failure: ApiFailure): ApiFailure {
  const placed = new Map<FormControl, string[]>();
  const unplaced: FieldRefusal[] = [];
  for (const refusal of failure.fields) {
    const control = findControl(form, refusal.name);
    if (control) {
      placed.set(control, [...(placed.get(control) ?? []), toSentence(refusal.message)]);
    } else {
      unplaced.push(refusal);
    }
  }
  if (placed.size === 0) {
    return failure;
  }
  placed.forEach((messages, control) => setServerError(control, messages.join(' ')));
  const others = unplaced.map((refusal) => ` ${refusal.name} : ${toSentence(refusal.message)}`);
  return { ...failure, message: 'Corrigez les champs signalés.' + others.join('') };
}

/** Le serveur écrit `skills[0].level`, Angular attend `skills.0.level`. Un champ désactivé n'affiche pas d'erreur. */
function findControl(form: FormGroup, name: string): FormControl | null {
  const control = form.get(name.replace(/\[(\d+)\]/g, '.$1'));
  return control instanceof FormControl && control.enabled ? control : null;
}

function allControls(control: AbstractControl): AbstractControl[] {
  return control instanceof FormGroup || control instanceof FormArray
    ? Object.values(control.controls as Record<string, AbstractControl>).flatMap(allControls)
    : [control];
}

/** Le back-end écrit « obligatoire » : sous un champ, on lit mieux « Obligatoire. ». */
function toSentence(message: string): string {
  const text = message.trim();
  return text.charAt(0).toUpperCase() + text.slice(1) + (/[.!?…]$/.test(text) ? '' : '.');
}
