import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { catchError, map, merge, of, scan, startWith, switchMap } from 'rxjs';
import { AttachmentUrlService } from '../../../../core/services/attachment-url.service';
import { ChatAttachment } from '../../models/chat-view.model';
import { FileUtils } from '../../../../utils';

type ResolvedUrls = ReadonlyMap<string, string | null>;

@Component({
  selector: 'app-message-attachments',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './message-attachments.component.html',
  styleUrl: './message-attachments.component.scss',
  host: {
    class: 'attachment-list',
    '[class.attachment-list--grid]': 'variant() === "grid"',
  },
})
export class MessageAttachmentsComponent {
  private readonly attachmentUrls = inject(AttachmentUrlService);

  readonly attachments = input.required<readonly ChatAttachment[]>();
  readonly variant = input<'inline' | 'grid'>('inline');

  private readonly resolved = toSignal(
    toObservable(this.attachments).pipe(
      switchMap(list => {
        if (!list.length) {
          return of<ResolvedUrls>(new Map());
        }
        const lookups = list.map(attachment =>
          this.attachmentUrls.resolve(attachment.fileItemId).pipe(
            map(url => [attachment.fileItemId, url] as const),
            catchError(() => of([attachment.fileItemId, null] as const))
          )
        );
        return merge(...lookups).pipe(
          scan<readonly [string, string | null], ResolvedUrls>(
            (acc, [id, url]) => new Map(acc).set(id, url),
            new Map()
          ),
          startWith<ResolvedUrls>(new Map())
        );
      })
    ),
    { initialValue: new Map() as ResolvedUrls }
  );

  protected urlFor(attachment: ChatAttachment): string | null {
    return this.resolved().get(attachment.fileItemId) ?? null;
  }

  protected hasFailed(attachment: ChatAttachment): boolean {
    const urls = this.resolved();
    return urls.has(attachment.fileItemId) && urls.get(attachment.fileItemId) === null;
  }

  protected formatSize(size: number | null): string {
    return FileUtils.formatSize(size);
  }

  protected toneFor(mimeType: string | null): string {
    return FileUtils.toneFor(mimeType);
  }

  protected extensionFor(fileName: string): string {
    return FileUtils.extensionFor(fileName);
  }
}
