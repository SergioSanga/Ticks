import { ChangeDetectionStrategy, Component, input, output, signal } from '@angular/core';
import { ToolbarComponent, ToolbarCommand } from '../../../../shared/components/toolbar';

@Component({
  selector: 'app-message-composer',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ToolbarComponent],
  templateUrl: './message-composer.component.html',
  styleUrl: './message-composer.component.scss',
  host: { class: 'composer' },
})
export class MessageComposerComponent {
  readonly channelName = input.required<string>();
  readonly typingUserName = input<string | null>(null);
  readonly send = output<string>();

  protected readonly text = signal('');

  protected readonly formatCommands: (ToolbarCommand | '|')[] = [
    { id: 'bold', glyph: 'B', style: 'bold', label: 'Negrita' },
    { id: 'italic', glyph: 'I', style: 'italic', label: 'Cursiva' },
    { id: 'strike', glyph: 'S', style: 'strike', label: 'Tachado' },
    { id: 'code', glyph: '</>', style: 'code', label: 'Código' },
    { id: 'quote', glyph: '❝', label: 'Cita' },
    { id: 'list', glyph: '≡', label: 'Lista' },
    { id: 'ordered-list', glyph: '1.', style: 'code', label: 'Lista numerada' },
  ];

  protected submit(): void {
    const value = this.text().trim();
    if (!value) {
      return;
    }

    this.send.emit(value);
    this.text.set('');
  }
}
