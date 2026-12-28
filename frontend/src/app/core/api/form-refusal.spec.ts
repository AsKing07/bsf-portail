import { FormArray, FormControl, FormGroup, Validators } from '@angular/forms';
import { ApiFailure, FieldRefusal } from './api-failure';
import { readyToSend, showRefusal } from './form-refusal';

const refusal = (...fields: FieldRefusal[]): ApiFailure => ({
  kind: 'refus',
  status: 400,
  code: 'REQUETE_INVALIDE',
  message: 'Message du serveur.',
  fields,
});

const newForm = () =>
  new FormGroup({
    title: new FormControl('Refonte', Validators.required),
    code: new FormControl({ value: 'P-1', disabled: true }),
    skills: new FormArray([new FormGroup({ level: new FormControl('N2') })]),
  });

describe('showRefusal', () => {
  it('place chaque refus sous son champ, même dans une liste', () => {
    const form = newForm();
    const shown = showRefusal(
      form,
      refusal(
        { name: 'title', message: 'trop vague' },
        { name: 'title', message: 'Déjà utilisé.' },
        { name: 'skills[0].level', message: 'niveau inconnu' },
      ),
    );
    expect(form.controls.title.errors).toEqual({ serveur: 'Trop vague. Déjà utilisé.' });
    expect(form.get('skills.0.level')?.errors).toEqual({ serveur: 'Niveau inconnu.' });
    expect(form.controls.title.touched).toBe(true);
    expect(shown.message).toBe('Corrigez les champs signalés.');
  });

  it('garde en haut les refus sans champ visible', () => {
    const shown = showRefusal(
      newForm(),
      refusal(
        { name: 'title', message: 'trop vague' },
        { name: 'code', message: 'figé' },
        { name: 'skills', message: 'deux au moins' },
      ),
    );
    expect(shown.message).toBe(
      'Corrigez les champs signalés. code : Figé. skills : Deux au moins.',
    );
  });

  it('laisse le message du serveur si aucun champ ne correspond', () => {
    const form = newForm();
    for (const failure of [refusal(), refusal({ name: 'inconnu', message: 'obligatoire' })]) {
      expect(showRefusal(form, failure)).toBe(failure);
    }
    expect(form.valid).toBe(true);
  });
});

describe('readyToSend', () => {
  it('retire les refus du serveur, mais garde les erreurs de saisie', () => {
    const form = newForm();
    showRefusal(form, refusal({ name: 'skills[0].level', message: 'niveau inconnu' }));
    expect(form.invalid).toBe(true);
    expect(readyToSend(form)).toBe(true);
    form.controls.title.setValue('');
    expect(readyToSend(form)).toBe(false);
    expect(form.controls.title.touched).toBe(true);
  });
});
