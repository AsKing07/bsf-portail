import { Component, computed, inject } from '@angular/core';
import { AuthService } from '../auth/auth.service';
import { roleLabel } from '../auth/roles';

/** Accueil provisoire : prouve la connexion. Les écrans métier arrivent avec leurs tickets. */
@Component({
  selector: 'app-home-page',
  template: `
    @if (user(); as u) {
      <h1>Bonjour {{ u.firstName }}</h1>
      <p class="secondaire">Vous êtes connecté au Portail B-School Factory.</p>
      <dl class="carte">
        <dt>Adresse e-mail</dt>
        <dd>{{ u.email }}</dd>
        <dt>{{ u.roles.length > 1 ? 'Rôles' : 'Rôle' }}</dt>
        <dd>{{ roleLabels() }}</dd>
      </dl>
    }
  `,
  styleUrl: './home.page.css',
})
export class HomePage {
  private readonly auth = inject(AuthService);
  protected readonly user = this.auth.user;
  protected readonly roleLabels = computed(() => (this.user()?.roles ?? []).map(roleLabel).join(', '));
}
