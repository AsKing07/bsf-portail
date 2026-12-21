import { DOCUMENT } from '@angular/common';
import { Component, inject } from '@angular/core';

/**
 * Affichée quand le Portail ne peut pas joindre bsf-auth : configuration invalide, service arrêté, ou
 * origine du Portail non autorisée par bsf-auth. Le détail technique est dans la console du navigateur.
 */
@Component({
  selector: 'app-indisponible-page',
  templateUrl: './indisponible-page.html',
  styleUrl: './indisponible-page.scss',
})
export class IndisponiblePage {
  private readonly document = inject(DOCUMENT);

  /** Recharge le Portail depuis l'accueil : configuration et connexion sont relues. */
  protected retry(): void {
    this.document.location.assign('/');
  }
}
