import { Pipe, PipeTransform } from '@angular/core';

@Pipe({
  name: 'taskCode',
  standalone: true,
})
export class TaskCodePipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    if (!value) return '';
    return value.toUpperCase();
  }
}
