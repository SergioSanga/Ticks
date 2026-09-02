import { Pipe, PipeTransform } from '@angular/core';

@Pipe({
  name: 'taskDate',
  standalone: true,
})
export class TaskDatePipe implements PipeTransform {
  transform(value: string): string {
    if (!value) return '';
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return value;
    return new Intl.DateTimeFormat('es-ES', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
    }).format(date);
  }
}
