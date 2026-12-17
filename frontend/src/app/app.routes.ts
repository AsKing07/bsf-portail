import { Routes } from '@angular/router';
import { authGuard } from './auth/auth.guard';
import { CallbackPage } from './pages/callback.page';
import { HomePage } from './pages/home.page';

export const routes: Routes = [
  { path: 'callback', component: CallbackPage, title: 'Connexion — Portail B-School Factory' },
  { path: '', component: HomePage, canActivate: [authGuard], title: 'Accueil — Portail B-School Factory' },
  { path: '**', redirectTo: '' },
];
