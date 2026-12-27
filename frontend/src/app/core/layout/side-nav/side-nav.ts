import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '@core/auth/auth.service';
import { navigationFor } from './navigation';

/** Menu latéral (« Navigation / Élément », Figma 2004:32). Absent si aucun rôle n'ouvre de page. */
@Component({
  selector: 'app-side-nav',
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './side-nav.html',
  styleUrl: './side-nav.scss',
})
export class SideNav {
  private readonly user = inject(AuthService).user;
  protected readonly sections = computed(() => navigationFor(this.user()?.roles ?? []));

  /**
   * Une page sous une entrée la garde active (`/sujets/42` → « Mes sujets »), sauf si une autre entrée est plus précise
   * (`/sujets/nouveau`) : sinon deux entrées seraient actives.
   */
  protected isPrefixOfAnother(link: string): boolean {
    return this.sections().some((s) => s.entries.some((e) => e.link.startsWith(`${link}/`)));
  }
}
