import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../auth/auth.service';

/**
 * Retour de bsf-auth (`/callback`). L'échange du code contre les jetons a déjà eu lieu au démarrage
 * (AuthService.init) ; cette page renvoie vers la page demandée, ou propose de réessayer.
 */
@Component({
  selector: 'app-callback-page',
  template: `
    @if (failed()) {
      <section class="etat" role="alert">
        <h1>Connexion impossible</h1>
        <p>La connexion n'a pas pu aboutir. Réessayez ; si le problème persiste, contactez un administrateur.</p>
        <button type="button" class="bouton bouton--principal" (click)="retry()">Réessayer</button>
      </section>
    } @else {
      <p class="etat" role="status">Connexion en cours…</p>
    }
  `,
  styleUrl: './callback.page.css',
})
export class CallbackPage implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly failed = signal(false);

  ngOnInit(): void {
    if (this.auth.isLoggedIn()) {
      void this.router.navigateByUrl(this.auth.returnUrl(), { replaceUrl: true });
    } else {
      this.failed.set(true);
    }
  }

  protected retry(): void {
    this.auth.login('/');
  }
}
