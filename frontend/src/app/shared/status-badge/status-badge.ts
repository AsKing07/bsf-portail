import { Component, computed, input } from '@angular/core';
import { StatusObject, statusDisplay } from './status';

/** « Badge de statut » : `<app-status-badge object="sujet" [status]="subject.status" />`. */
@Component({
  selector: 'app-status-badge',
  templateUrl: './status-badge.html',
  styleUrl: './status-badge.scss',
  host: { '[class]': "'ton--' + display().tone" },
})
export class StatusBadge {
  readonly object = input.required<StatusObject>();
  readonly status = input.required<string>();
  protected readonly display = computed(() => statusDisplay(this.object(), this.status()));
}
