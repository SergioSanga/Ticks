import { Directive, computed, input } from '@angular/core';

@Directive({
  selector: '[appDueDateBadge]',
  standalone: true,
  host: {
    '[class.due-badge]': 'true',
    '[class.due-badge--overdue]': 'urgency() === "overdue"',
    '[class.due-badge--danger]': 'urgency() === "danger"',
    '[class.due-badge--warning]': 'urgency() === "warning"',
    '[class.due-badge--ok]': 'urgency() === "ok"',
    '[class.due-badge--none]': 'urgency() === "none"',
  },
})
export class DueDateBadgeDirective {
  readonly dueDate = input<string | null | undefined>(null);
  readonly status = input<string | null>(null);

  readonly urgency = computed(() => {
    const due = this.dueDate();
    const status = this.status();
    if (!due) return 'none';
    if (status === 'done') return 'ok';
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const d = new Date(due);
    d.setHours(0, 0, 0, 0);
    if (Number.isNaN(d.getTime())) return 'none';
    const diff = Math.ceil((d.getTime() - today.getTime()) / 86400000);
    if (diff < 0) return 'overdue';
    if (diff <= 5) return 'danger';
    if (diff <= 10) return 'warning';
    return 'ok';
  });
}
