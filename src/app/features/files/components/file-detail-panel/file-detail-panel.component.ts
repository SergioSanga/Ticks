import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FileEntry } from '../../../../models';
import { FileUtils } from '../../../../utils';

@Component({
  selector: 'app-file-detail-panel',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [DatePipe],
  templateUrl: './file-detail-panel.component.html',
  styleUrl: './file-detail-panel.component.scss',
  host: { class: 'file-detail' },
})
export class FileDetailPanelComponent {
  readonly file = input.required<FileEntry>();
  readonly uploaderName = input('');
  readonly previewUrl = input<string | null>(null);
  readonly downloading = input(false);

  readonly closed = output<void>();
  readonly downloadRequested = output<string>();
  readonly deleteRequested = output<string>();

  readonly size = computed(() => FileUtils.formatSize(this.file().fileSize));
  readonly isImage = computed(() => FileUtils.isImage(this.file().mimeType));
  readonly extension = computed(() => FileUtils.extensionFor(this.file().name));
  readonly tone = computed(() => FileUtils.toneFor(this.file().mimeType));
}
