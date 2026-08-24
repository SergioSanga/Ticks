import { ChangeDetectionStrategy, Component, input, output, signal } from '@angular/core';

interface ComposerTool {
  readonly symbol: string;
  readonly modifier: string;
  readonly label: string;
}

@Component({
  selector: 'app-message-composer',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './message-composer.component.html',
  styleUrl: './message-composer.component.scss',
  host: { class: 'composer' },
})
export class MessageComposerComponent {
  readonly channelName = input.required<string>();
  readonly typingUserName = input<string | null>(null);
  readonly send = output<string>();

  protected readonly text = signal('');

  protected readonly formatTools: readonly ComposerTool[] = [
    { symbol: 'B', modifier: 'bold', label: 'Negrita' },
    { symbol: 'I', modifier: 'italic', label: 'Cursiva' },
    { symbol: 'S', modifier: 'strike', label: 'Tachado' },
    { symbol: '</>', modifier: 'mono', label: 'Código' },
    { symbol: '❝', modifier: '', label: 'Cita' },
    { symbol: '≡', modifier: '', label: 'Lista' },
    { symbol: '1.', modifier: 'mono', label: 'Lista numerada' },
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
