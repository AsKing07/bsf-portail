import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';

/** Fil d'Ariane : les pages au-dessus de celle-ci, puis le nom de la page, sans lien. */
@Component({
  selector: 'app-breadcrumb',
  imports: [RouterLink],
  templateUrl: './breadcrumb.html',
  styleUrl: './breadcrumb.scss',
})
export class Breadcrumb {
  readonly parents = input.required<readonly { label: string; link: string }[]>();
  readonly current = input.required<string>();
}
