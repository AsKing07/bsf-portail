import { Component, ElementRef, viewChild } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Footer } from '@core/layout/footer/footer';
import { ProductBar } from '@core/layout/product-bar/product-bar';
import { RoleBanner } from '@core/layout/role-banner/role-banner';
import { SideNav } from '@core/layout/side-nav/side-nav';

@Component({
  imports: [RouterOutlet, ProductBar, RoleBanner, SideNav, Footer],
  selector: 'app-root',
  styleUrl: './app.scss',
  templateUrl: './app.html',
})
export class App {
  private readonly content = viewChild.required<ElementRef<HTMLElement>>('content');

  /** Au clavier : saute la barre et le menu. Un simple lien `#contenu` changerait de page, à cause de <base href>. */
  protected skipToContent(event: Event): void {
    event.preventDefault();
    this.content().nativeElement.focus();
  }
}
