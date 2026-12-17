import { Component } from '@angular/core';

/**
 * « Gabarit / Pied de page » (Figma 2022:16). Les cinq pages du pied sont hors périmètre MVP :
 * affichées comme texte, sans lien, comme dans le prototype.
 */
@Component({
  selector: 'app-footer',
  template: `
    <footer class="pied">
      <span>Portail B-School Factory</span>
      <span aria-hidden="true">·</span>
      <span>Version de développement</span>
      <span class="liens">
        <span>Aide</span><span>Contact</span><span>Accessibilité</span><span>Confidentialité</span><span>Mentions légales</span>
      </span>
    </footer>
  `,
  styleUrl: './footer.component.css',
})
export class FooterComponent {}
