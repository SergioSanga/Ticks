import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { PendingAttachment } from '../../../../models';
import { FileUtils } from '../../../../utils';

@Component({
  selector: 'app-composer-attachments',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './composer-attachments.component.html',
  styleUrl: './composer-attachments.component.scss',
  host: { class: 'attachments' },
})
export class ComposerAttachmentsComponent {
  readonly attachments = input.required<readonly PendingAttachment[]>();
  readonly removed = output<string>();
  readonly retried = output<string>();

  formatSize(bytes: number): string {
    return FileUtils.formatSize(bytes);
  }

  iconFor(mimeType: string): string {
    return FileUtils.iconFor(mimeType);
  }

  isUploading(attachment: PendingAttachment): boolean {
    return attachment.fileItemId === null && attachment.error === null;
  }
}
