import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { catchError, distinctUntilChanged, of, startWith, switchMap, timeout } from 'rxjs';
import { AuthStore } from '../../../auth/store/auth.store';
import { ChatMessage } from '../../models/chat-view.model';
import { LinkPreview, PreviewMode } from '../../models/link-preview.model';
import { MessageService } from '../../services/message.service';
import { LinkPreviewPreferencesService } from '../../services/link-preview-preferences.service';

@Component({
  selector: 'app-link-previews',
  standalone: true,
  imports: [],
  templateUrl: './link-previews.component.html',
  styleUrl: './link-previews.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LinkPreviewsComponent {
  readonly message = input.required<ChatMessage>();
  private readonly api = inject(MessageService);
  private readonly auth = inject(AuthStore);
  private readonly preferences = inject(LinkPreviewPreferencesService);
  private readonly failedImages = signal<readonly string[]>([]);
  private readonly request = computed(() => ({
    userId: this.auth.user()?.id,
    workspaceId: this.message().workspaceId,
    conversationId: this.message().conversationId,
    messageId: this.message().id,
    body: this.message().body,
  }));

  protected readonly previews = toSignal(
    toObservable(this.request).pipe(
      distinctUntilChanged((previous, next) => JSON.stringify(previous) === JSON.stringify(next)),
      switchMap(({ userId, workspaceId, conversationId, messageId }) =>
        userId && workspaceId && conversationId
          ? this.api.getLinkPreviews(workspaceId, conversationId, messageId).pipe(
              timeout(15000),
              catchError(() => of<LinkPreview[]>([])),
              startWith([] as LinkPreview[])
            )
          : of<LinkPreview[]>([])
      )
    ),
    { initialValue: [] }
  );

  protected mode(preview: LinkPreview): PreviewMode {
    return this.preferences.mode(this.key(preview));
  }

  protected setMode(preview: LinkPreview, mode: PreviewMode, event: Event): void {
    event.stopPropagation();
    this.preferences.setMode(this.key(preview), mode);
  }

  protected image(preview: LinkPreview): string | null {
    const image = preview.image;
    return image &&
      /^data:image\/(png|jpeg);base64,[A-Za-z0-9+/=]+$/.test(image) &&
      !this.failedImages().includes(image)
      ? image
      : null;
  }

  protected onImageError(image: string): void {
    this.failedImages.update(images => [...images, image]);
  }

  protected hostname(url: string): string {
    try {
      return new URL(url).hostname;
    } catch {
      return '';
    }
  }

  private key(preview: LinkPreview): string {
    return JSON.stringify([
      this.auth.user()?.id,
      this.message().workspaceId,
      this.message().conversationId,
      this.message().id,
      preview.url,
    ]);
  }
}
