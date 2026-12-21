import { Component, computed, inject } from '@angular/core';
import { AuthService } from '@core/auth/auth.service';
import { roleLabel } from '@core/auth/roles';

/** « Gabarit / Bandeau de rôle » (Figma 2004:23) : rend visible qui est connecté, données fictives. */
@Component({
  selector: 'app-role-banner',
  templateUrl: './role-banner.html',
  styleUrl: './role-banner.scss',
})
export class RoleBanner {
  protected readonly user = inject(AuthService).user;
  protected readonly roles = computed(() => (this.user()?.roles ?? []).map(roleLabel).join(', '));
}
