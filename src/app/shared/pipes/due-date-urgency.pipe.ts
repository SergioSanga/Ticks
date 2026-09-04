import { Pipe, PipeTransform } from '@angular/core';

export type DueDateUrgency = 'overdue' | 'danger' | 'warning' | 'ok' | 'none';

@Pipe({
  name: 'dueDateUrgency',
  standalone: true,
})
export class DueDateUrgencyPipe implements PipeTransform {
  transform(dueDate: string | null | undefined, status?: string): DueDateUrgency {
    if (!dueDate) return 'none';
    if (status === 'done') return 'ok';
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const due = new Date(dueDate);
    due.setHours(0, 0, 0, 0);
    if (Number.isNaN(due.getTime())) return 'none';
    const diff = Math.ceil((due.getTime() - today.getTime()) / 86400000);
    if (diff < 0) return 'overdue';
    if (diff <= 5) return 'danger';
    if (diff <= 10) return 'warning';
    return 'ok';
  }
}
