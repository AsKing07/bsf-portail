import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '@core/auth/auth.service';

/**
 * Retour de bsf-auth (`/callback`). L'échange du code contre les jetons a déjà eu lieu au démarrage
 * (AuthService.init) ; cette page renvoie vers la page demandée, ou propose de réessayer.
 */
@Component({
  selector: 'app-callback-page',
  templateUrl: './callback-page.html',
  styleUrl: './callback-page.scss',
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
