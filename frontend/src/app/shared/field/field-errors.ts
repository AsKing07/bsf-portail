import { AbstractControl, ValidationErrors, ValidatorFn } from '@angular/forms';

/** Erreur posée par l'écran après un refus du serveur sur un champ précis : voir {@link setServerError}. */
const SERVER_ERROR = 'serveur';

type MessageFactory = (detail: Record<string, unknown>) => string;

const DEFAULT_MESSAGES: Readonly<Record<string, MessageFactory>> = {
  required: () => 'Ce champ est obligatoire.',
  blank: () => 'Ce champ est obligatoire.',
  maxlength: (d) => `Trop long : ${d['actualLength']} caractères, ${d['requiredLength']} au plus.`,
  minlength: (d) => `Trop court : ${d['requiredLength']} caractères au moins.`,
  email: () => 'Adresse e-mail invalide, par exemple prenom.nom@exemple.test.',
  httpsUrl: () => 'Le lien doit commencer par https://.',
  min: (d) => `Valeur trop petite : ${d['min']} au moins.`,
  max: (d) => `Valeur trop grande : ${d['max']} au plus.`,
};

export function errorMessage(
  errors: ValidationErrors,
  custom: Readonly<Record<string, string>>,
): string {
  const [name, detail] = Object.entries(errors)[0];
  if (name === SERVER_ERROR) {
    return String(detail);
  }
  return (
    custom[name] ??
    DEFAULT_MESSAGES[name]?.((detail ?? {}) as Record<string, unknown>) ??
    'Valeur invalide.'
  );
}

/** Affiche sous un champ le message d'un refus du serveur. Il disparaît dès que l'utilisateur modifie le champ. */
export function setServerError(control: AbstractControl, message: string): void {
  control.setErrors({ [SERVER_ERROR]: message });
  control.markAsTouched();
}

/** Retire le refus du serveur, sans toucher aux autres erreurs du champ. */
export function clearServerError(control: AbstractControl): void {
  if (control.hasError(SERVER_ERROR)) {
    control.updateValueAndValidity();
  }
}

/** Refuse un texte fait d'espaces, comme la base. À ajouter à `Validators.required`. */
export const notBlank: ValidatorFn = (control) =>
  typeof control.value === 'string' && control.value !== '' && control.value.trim() === ''
    ? { blank: true }
    : null;

/** Lien facultatif, en https seulement (RG-24). */
export const httpsUrl: ValidatorFn = (control) =>
  control.value && !/^https:\/\/\S+$/.test(control.value) ? { httpsUrl: true } : null;
