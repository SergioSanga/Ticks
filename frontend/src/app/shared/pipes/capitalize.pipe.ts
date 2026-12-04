import { Pipe, PipeTransform } from '@angular/core';

@Pipe({
  name: 'capitalize',
  standalone: true,
})
export class CapitalizePipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    if (!value) return '';
    const trimmed = value.trimStart();
    if (!trimmed) return value;
    const first = trimmed.charAt(0).toLocaleUpperCase('es-ES');
    return first + trimmed.slice(1);
  }
}
