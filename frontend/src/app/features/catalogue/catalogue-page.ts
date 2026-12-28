import { HttpClient, httpResource } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ResourceState } from '@core/api/resource-state';
import { ApiFailure, toApiFailure } from '@core/api/api-failure';
import { readyToSend, showRefusal } from '@core/api/form-refusal';
import { Breadcrumb } from '@shared/breadcrumb/breadcrumb';
import { Field } from '@shared/field/field';
import { FieldControl } from '@shared/field/field-control';
import { httpsUrl, notBlank } from '@shared/field/field-errors';
import { Message } from '@shared/message/message';
import { Pagination } from '@shared/pagination/pagination';
import { ScreenState } from '@shared/screen-state/screen-state';
import { Sort, SortHeader } from '@shared/sort-header/sort-header';
import { STATUSES, StatusObject } from '@shared/status-badge/status';
import { StatusBadge } from '@shared/status-badge/status-badge';
import { Steps } from '@shared/steps/steps';
import { firstValueFrom } from 'rxjs';
import { Program } from './program.model';

/**
 * Page modèle, visible en développement seulement : chaque composant commun, une lecture et un envoi à l'API. À lire
 * avant d'écrire son premier écran, et à copier.
 */
@Component({
  selector: 'app-catalogue-page',
  imports: [
    Breadcrumb,
    Field,
    FieldControl,
    Message,
    Pagination,
    ReactiveFormsModule,
    ResourceState,
    ScreenState,
    SortHeader,
    StatusBadge,
    Steps,
  ],
  templateUrl: './catalogue-page.html',
})
export class CataloguePage {
  private readonly http = inject(HttpClient);

  // --- Lire : la requête part à l'ouverture, et repart si un signal lu dans l'adresse change.
  protected readonly programs = httpResource<Program[]>(() => '/api/v1/programs');

  protected readonly sort = signal<Sort>({ key: 'code', direction: 'asc' });
  protected readonly sortedPrograms = computed(() => {
    const { key, direction } = this.sort();
    const sign = direction === 'asc' ? 1 : -1;
    const value = (p: Program) => (key === 'label' ? p.label : p.code);
    return [...(this.programs.value() ?? [])].sort(
      (a, b) => sign * value(a).localeCompare(value(b), 'fr'),
    );
  });

  // --- Envoyer : un formulaire réactif.
  protected readonly form = new FormGroup({
    title: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, notBlank, Validators.maxLength(200)],
    }),
    problem: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, notBlank],
    }),
    program: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    link: new FormControl('', { nonNullable: true, validators: [httpsUrl] }),
  });
  protected readonly sending = signal(false);
  protected readonly sent = signal(false);
  protected readonly failure = signal<ApiFailure | null>(null);

  protected async submit(): Promise<void> {
    if (this.sending() || !readyToSend(this.form)) {
      return;
    }
    this.sending.set(true);
    this.sent.set(false);
    this.failure.set(null);
    try {
      // Cette route n'existe pas : le refus montre l'affichage d'une erreur du serveur.
      await firstValueFrom(this.http.post('/api/v1/examples', this.form.getRawValue()));
      this.sent.set(true);
    } catch (error) {
      this.failure.set(showRefusal(this.form, toApiFailure(error)));
    } finally {
      this.sending.set(false);
    }
  }

  // --- Démonstrations
  protected readonly badges = (Object.keys(STATUSES) as StatusObject[]).map((object) => ({
    object,
    codes: Object.keys(STATUSES[object]),
  }));
  protected readonly page = signal(2);
}
