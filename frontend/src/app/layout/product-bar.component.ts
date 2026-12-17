import { Component, computed, inject } from '@angular/core';
import { AuthService } from '../auth/auth.service';

/** « Gabarit / Barre produit » du design system (Figma 2004:18). */
@Component({
  selector: 'app-product-bar',
  template: `
    <header class="barre">
      <a class="marque" href="/">
        <img src="/img/logo-symbole.svg" width="24" height="24" alt="" />
        <span>Portail B-School Factory</span>
      </a>
      @if (user(); as u) {
        <div class="utilisateur">
          <span class="pastille" aria-hidden="true">{{ initials() }}</span>
          <span>{{ u.firstName }} {{ u.lastName }}</span>
        </div>
      }
    </header>
  `,
  styleUrl: './product-bar.component.css',
})
export class ProductBarComponent {
  protected readonly user = inject(AuthService).user;
  protected readonly initials = computed(() => {
    const u = this.user();
    return u ? `${u.firstName.charAt(0)}${u.lastName.charAt(0)}`.toUpperCase() : '';
  });
}
