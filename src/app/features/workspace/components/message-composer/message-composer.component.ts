import { ChangeDetectionStrategy, Component, input, output, signal } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';

interface ComposerTool {
  readonly icon: string;
  readonly label: string;
}

@Component({
  selector: 'app-message-composer',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [MatIconModule],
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
    { icon: 'format_bold', label: 'Negrita' },
    { icon: 'format_italic', label: 'Cursiva' },
    { icon: 'strikethrough_s', label: 'Tachado' },
    { icon: 'code', label: 'Código' },
    { icon: 'format_quote', label: 'Cita' },
    { icon: 'format_list_bulleted', label: 'Lista' },
    { icon: 'format_list_numbered', label: 'Lista numerada' },
  ];

  protected readonly attachTools: readonly ComposerTool[] = [
    { icon: 'add', label: 'Añadir' },
    { icon: 'attach_file', label: 'Adjuntar archivo' },
    { icon: 'image', label: 'Imagen' },
    { icon: 'mood', label: 'Emoji' },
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
