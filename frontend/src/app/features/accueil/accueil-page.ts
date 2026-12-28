import { Component, computed, inject } from '@angular/core';
import { AuthService } from '@core/auth/auth.service';
import { roleLabel } from '@core/auth/roles';

/** Accueil provisoire : prouve la connexion. Les écrans métier arrivent avec leurs tickets. */
@Component({
  selector: 'app-accueil-page',
  templateUrl: './accueil-page.html',
  styleUrl: './accueil-page.scss',
})
export class AccueilPage {
  private readonly auth = inject(AuthService);
  protected readonly user = this.auth.user;
  protected readonly roleLabels = computed(() =>
    (this.user()?.roles ?? []).map(roleLabel).join(', '),
  );
}
