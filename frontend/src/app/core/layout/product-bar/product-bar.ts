import { Component, computed, inject } from '@angular/core';
import { AuthService } from '@core/auth/auth.service';

/** « Gabarit / Barre produit » du design system (Figma 2004:18). */
@Component({
  selector: 'app-product-bar',
  templateUrl: './product-bar.html',
  styleUrl: './product-bar.scss',
})
export class ProductBar {
  protected readonly user = inject(AuthService).user;
  protected readonly initials = computed(() => {
    const u = this.user();
    return u ? `${u.firstName.charAt(0)}${u.lastName.charAt(0)}`.toUpperCase() : '';
  });
}
