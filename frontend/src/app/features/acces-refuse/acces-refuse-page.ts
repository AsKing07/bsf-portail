import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ScreenState } from '@shared/screen-state/screen-state';

/** Affichée par `roleGuard` à la place d'une page réservée à un autre rôle. */
@Component({
  selector: 'app-acces-refuse-page',
  imports: [RouterLink, ScreenState],
  templateUrl: './acces-refuse-page.html',
})
export class AccesRefusePage {}
