import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { catchError, map, merge, of, scan, startWith, switchMap } from 'rxjs';
import { AttachmentUrlService } from '../../../files/services/attachment-url.service';
import {
  AttachmentRow,
  AttachmentTile,
  AttachmentVariant,
  ChatAttachment,
} from '../../models/chat-view.model';
import { FileUtils } from '../../../../utils';
import { AttachmentUrl } from '../../../../models';
import { ResourceCardComponent } from '../../../../shared/components/resource-card';
import { MediaPlayerComponent } from '../../../../shared/components/media-player';

type ResolvedUrls = ReadonlyMap<string, AttachmentUrl>;

const FAILED: AttachmentUrl = { url: null, status: 'failed' };

const AUDIO_EXTENSIONS: ReadonlySet<string> = new Set([
  'MP3',
  'M4A',
  'OGG',
  'WAV',
  'AAC',
  'OPUS',
  'WEBA',
]);

const PENDING_LABEL = 'Cargando…';
const FAILED_LABEL = 'No disponible';

@Component({
  selector: 'app-message-attachments',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ResourceCardComponent, MediaPlayerComponent],
  templateUrl: './message-attachments.component.html',
  styleUrl: './message-attachments.component.scss',
  host: {
    class: 'attachment-list',
    '[class.attachment-list--grid]': 'variant() === "grid"',
    '[class.attachment-list--list]': 'variant() === "list"',
    '[class.attachment-list--empty]': '!visible().length',
  },
})
export class MessageAttachmentsComponent {
  private readonly attachmentUrls = inject(AttachmentUrlService);

  readonly attachments = input.required<readonly ChatAttachment[]>();
  readonly variant = input<AttachmentVariant>('inline');

  private readonly resolved = toSignal(
    toObservable(this.attachments).pipe(
      switchMap(list => {
        if (!list.length) {
          return of<ResolvedUrls>(new Map());
        }
        const lookups = list.map(attachment =>
          this.attachmentUrls.resolve(attachment.fileItemId).pipe(
            map(value => [attachment.fileItemId, value] as const),
            catchError(() => of([attachment.fileItemId, FAILED] as const))
          )
        );
        return merge(...lookups).pipe(
          scan<readonly [string, AttachmentUrl], ResolvedUrls>(
            (acc, [id, url]) => new Map(acc).set(id, url),
            new Map()
          ),
          startWith<ResolvedUrls>(new Map())
        );
      })
    ),
    { initialValue: new Map() as ResolvedUrls }
  );

  readonly visible = computed(() => {
    const urls = this.resolved();
    return this.attachments().filter(a => urls.get(a.fileItemId)?.status !== 'missing');
  });

  readonly rows = computed<readonly AttachmentRow[]>(() => {
    const urls = this.resolved();
    return this.visible().map(attachment => {
      const url = urls.get(attachment.fileItemId)?.url ?? null;
      const failed = urls.get(attachment.fileItemId)?.status === 'failed';
      return {
        id: attachment.fileItemId,
        url,
        resource: {
          id: attachment.fileItemId,
          name: attachment.fileName,
          extension: FileUtils.extensionFor(attachment.fileName),
          meta: url
            ? FileUtils.formatSize(attachment.fileSize)
            : failed
              ? FAILED_LABEL
              : PENDING_LABEL,
          tone: FileUtils.toneFor(attachment.mimeType),
        },
      };
    });
  });

  readonly tiles = computed<readonly AttachmentTile[]>(() => {
    const urls = this.resolved();
    return this.visible().map(attachment => ({
      id: attachment.fileItemId,
      url: urls.get(attachment.fileItemId)?.url ?? null,
      failed: urls.get(attachment.fileItemId)?.status === 'failed',
      kind: FileUtils.mediaKindFor(attachment.mimeType),
      name: attachment.fileName,
      size: FileUtils.formatSize(attachment.fileSize),
      extension: FileUtils.extensionFor(attachment.fileName),
      tone: FileUtils.toneFor(attachment.mimeType),
    }));
  });

  urlFor(attachment: ChatAttachment): string | null {
    return this.resolved().get(attachment.fileItemId)?.url ?? null;
  }

  isAudio(attachment: ChatAttachment): boolean {
    return (
      FileUtils.mediaKindFor(attachment.mimeType) === 'audio' ||
      AUDIO_EXTENSIONS.has(FileUtils.extensionFor(attachment.fileName))
    );
  }

  isVideo(attachment: ChatAttachment): boolean {
    return FileUtils.mediaKindFor(attachment.mimeType) === 'video';
  }

  hasFailed(attachment: ChatAttachment): boolean {
    return this.resolved().get(attachment.fileItemId)?.status === 'failed';
  }

  formatSize(size: number | null): string {
    return FileUtils.formatSize(size);
  }

  toneFor(mimeType: string | null): string {
    return FileUtils.toneFor(mimeType);
  }

  extensionFor(fileName: string): string {
    return FileUtils.extensionFor(fileName);
  }
}
