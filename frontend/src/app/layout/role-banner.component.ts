import { Component, computed, inject } from '@angular/core';
import { AuthService } from '../auth/auth.service';
import { roleLabel } from '../auth/roles';

/** « Gabarit / Bandeau de rôle » (Figma 2004:23) : rend visible qui est connecté, données fictives. */
@Component({
  selector: 'app-role-banner',
  template: `
    @if (user(); as u) {
      <div class="bandeau">
        <span class="petit">Vous êtes connecté en tant que :</span>
        <strong>{{ u.firstName }} {{ u.lastName }} — {{ roles() }}</strong>
        <span class="petit">(environnement de développement — données fictives)</span>
      </div>
    }
  `,
  styleUrl: './role-banner.component.css',
})
export class RoleBannerComponent {
  protected readonly user = inject(AuthService).user;
  protected readonly roles = computed(() => (this.user()?.roles ?? []).map(roleLabel).join(', '));
}
