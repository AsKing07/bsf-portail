import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Field } from './field';
import { FieldControl } from './field-control';
import { httpsUrl, notBlank, setServerError } from './field-errors';

@Component({
  imports: [Field, FieldControl, ReactiveFormsModule],
  template: `<form [formGroup]="form">
    <app-field
      label="Titre"
      hint="Court et parlant."
      [control]="form.controls.title"
      [messages]="{ required: 'Saisissez un titre.' }"
    >
      <input appFieldControl formControlName="title" />
    </app-field>
    <app-field label="Contraintes" [control]="form.controls.constraints">
      <textarea appFieldControl formControlName="constraints"></textarea>
    </app-field>
  </form>`,
})
class Host {
  readonly form = new FormGroup({
    title: new FormControl('', [Validators.required, notBlank, Validators.maxLength(5)]),
    constraints: new FormControl(''),
  });
}

async function render() {
  const fixture = TestBed.createComponent(Host);
  await fixture.whenStable();
  const el = fixture.nativeElement as HTMLElement;
  return { fixture, el, form: fixture.componentInstance.form, input: el.querySelector('input')! };
}
/** Le texte que lirait un lecteur d'écran après le libellé. */
const description = (el: HTMLElement, input: HTMLElement) =>
  el.querySelector(`#${input.getAttribute('aria-describedby')}`)?.textContent ?? '';

describe('Field', () => {
  it('relie le libellé et l’aide au champ, et signale l’obligation', async () => {
    const { el, input } = await render();
    expect(el.querySelector('label')?.getAttribute('for')).toBe(input.id);
    expect(input.getAttribute('aria-required')).toBe('true');
    expect(input.getAttribute('aria-invalid')).toBeNull();
    expect(description(el, input)).toContain('Court et parlant.');
    const optional = el.querySelector('textarea')!;
    expect(optional.getAttribute('aria-required')).toBeNull();
    expect(optional.id).not.toBe(input.id);
  });

  it('attend que le champ soit quitté pour montrer une erreur, puis l’efface une fois corrigée', async () => {
    const { fixture, el, input } = await render();
    expect(el.querySelector('.erreur')).toBeNull();
    input.dispatchEvent(new Event('blur'));
    await fixture.whenStable();
    expect(input.getAttribute('aria-invalid')).toBe('true');
    expect(description(el, input)).toContain('Saisissez un titre.');
    input.value = 'Refonte';
    input.dispatchEvent(new Event('input'));
    await fixture.whenStable();
    expect(description(el, input)).toContain('7 caractères, 5 au plus');
    input.value = 'Ok';
    input.dispatchEvent(new Event('input'));
    await fixture.whenStable();
    expect(input.getAttribute('aria-invalid')).toBeNull();
  });

  it('montre toutes les erreurs après une tentative d’envoi', async () => {
    const { fixture, el, form } = await render();
    form.markAllAsTouched();
    await fixture.whenStable();
    expect(el.querySelectorAll('.erreur')).toHaveLength(1);
  });

  it('affiche un refus du serveur sous le champ, jusqu’à la prochaine modification', async () => {
    const { fixture, el, form, input } = await render();
    form.controls.title.setValue('Ok');
    setServerError(form.controls.title, 'Ce titre existe déjà.');
    await fixture.whenStable();
    expect(description(el, input)).toContain('Ce titre existe déjà.');
    form.controls.title.setValue('Autre');
    await fixture.whenStable();
    expect(input.getAttribute('aria-invalid')).toBeNull();
  });
});

describe('Règles de saisie', () => {
  it('refuse un texte fait d’espaces et un lien qui n’est pas en https', () => {
    expect(notBlank(new FormControl('   '))).toEqual({ blank: true });
    expect(notBlank(new FormControl(''))).toBeNull(); // c'est le rôle de Validators.required
    expect(httpsUrl(new FormControl(''))).toBeNull();
    expect(httpsUrl(new FormControl('https://exemple.test/cdc'))).toBeNull();
    expect(httpsUrl(new FormControl('http://exemple.test'))).toEqual({ httpsUrl: true });
    expect(httpsUrl(new FormControl('javascript:alert(1)'))).toEqual({ httpsUrl: true });
  });
});
