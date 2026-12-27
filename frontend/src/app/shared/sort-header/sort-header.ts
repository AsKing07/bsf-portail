import { Component, computed, input, model } from '@angular/core';

export interface Sort {
  key: string;
  direction: 'asc' | 'desc';
}

/** « Tableau / En-tête de colonne » triable (Figma 16:17) : `<th appSortHeader="depositedAt" [(sort)]="sort">Déposé le</th>`. */
@Component({
  // Sur un <th> : un élément à nous casserait la structure du tableau.
  selector: 'th[appSortHeader]',
  templateUrl: './sort-header.html',
  styleUrl: './sort-header.scss',
  host: { scope: 'col', '[attr.aria-sort]': 'ariaSort()' },
})
export class SortHeader {
  readonly key = input.required<string>({ alias: 'appSortHeader' });
  readonly sort = model.required<Sort>();

  protected readonly direction = computed(() =>
    this.sort().key === this.key() ? this.sort().direction : null,
  );
  protected readonly ariaSort = computed(() => {
    const direction = this.direction();
    return direction === null ? 'none' : direction === 'asc' ? 'ascending' : 'descending';
  });

  protected toggle(): void {
    this.sort.set({ key: this.key(), direction: this.direction() === 'asc' ? 'desc' : 'asc' });
  }
}
