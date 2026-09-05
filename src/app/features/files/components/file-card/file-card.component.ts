import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { FileCard } from '../../models/file-view.model';

@Component({
  selector: 'app-file-card',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './file-card.component.html',
  styleUrl: './file-card.component.scss',
  host: { class: 'file-card' },
})
export class FileCardComponent {
  readonly file = input.required<FileCard>();
  readonly previewUrl = input<string | null>(null);
  readonly selected = input(false);

  readonly opened = output<string>();
  readonly favoriteToggled = output<string>();
}
