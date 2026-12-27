import { Component, computed, input, model } from '@angular/core';

/** « Tableau / Pagination » (Figma 16:62). Les pages commencent à 1 : `<app-pagination [total]="143" [(page)]="page" />`. */
@Component({
  selector: 'app-pagination',
  templateUrl: './pagination.html',
  styleUrl: './pagination.scss',
})
export class Pagination {
  readonly total = input.required<number>();
  readonly size = input(20);
  readonly page = model(1);

  protected readonly pageCount = computed(() => Math.max(1, Math.ceil(this.total() / this.size())));
  protected readonly range = computed(() => {
    const first = this.total() === 0 ? 0 : (this.page() - 1) * this.size() + 1;
    return `${first}–${Math.min(this.page() * this.size(), this.total())} sur ${this.total()}`;
  });
  protected readonly entries = computed(() => pageEntries(this.page(), this.pageCount()));

  protected go(page: number): void {
    if (page >= 1 && page <= this.pageCount()) {
      this.page.set(page);
    }
  }
}

/** Première page, dernière page et voisines de la page courante ; `null` marque un saut (« … »). */
export function pageEntries(current: number, count: number): (number | null)[] {
  const shown = [...new Set([1, current - 1, current, current + 1, count])].filter(
    (p) => p >= 1 && p <= count,
  );
  return shown.flatMap((p, i) => {
    const gap = i === 0 ? 1 : p - shown[i - 1];
    // Un seul numéro manquant : l'écrire prend la même place que « … ».
    return gap === 2 ? [p - 1, p] : gap > 2 ? [null, p] : [p];
  });
}
