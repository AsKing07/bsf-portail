import { HttpResourceRef } from '@angular/common/http';
import { Component, computed, inject, input } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '@core/auth/auth.service';
import { ScreenState, ScreenStateKind } from '@shared/screen-state/screen-state';
import { toApiFailure } from './api-failure';

/**
 * Affiche l'attente ou l'échec d'un `httpResource`, de la même façon sur tous les écrans :
 *
 * ```html
 * @if (subjects.hasValue()) { ...le contenu... } @else { <app-resource-state [resource]="subjects" /> }
 * ```
 */
@Component({
  selector: 'app-resource-state',
  imports: [ScreenState],
  templateUrl: './resource-state.html',
})
export class ResourceState {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly resource = input.required<HttpResourceRef<unknown>>();

  protected readonly failure = computed(() => {
    const error = this.resource().error();
    return error ? toApiFailure(error) : null;
  });

  protected readonly state = computed<{ kind: ScreenStateKind; title: string }>(() => {
    switch (this.failure()?.kind) {
      case undefined:
        return { kind: 'chargement', title: 'Chargement…' };
      case 'interdit':
        return { kind: 'acces-refuse', title: 'Accès refusé' };
      case 'introuvable':
        return { kind: 'introuvable', title: 'Élément introuvable' };
      case 'session':
        return { kind: 'erreur', title: 'Session expirée' };
      default:
        return { kind: 'erreur', title: 'Impossible de charger les données' };
    }
  });

  protected retry(): void {
    this.resource().reload();
  }

  protected login(): void {
    this.auth.login(this.router.url);
  }
}
