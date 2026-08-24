import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { Resource } from './resource-card.model';

@Component({
  selector: 'app-resource-card',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './resource-card.component.html',
  styleUrl: './resource-card.component.scss',
})
export class ResourceCardComponent {
  readonly resource = input.required<Resource>();
  readonly opened = output<string>();
}
