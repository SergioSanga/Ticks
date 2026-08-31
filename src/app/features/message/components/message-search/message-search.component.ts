import {
  ChangeDetectionStrategy,
  Component,
  EventEmitter,
  Output,
  computed,
  inject,
  OnInit,
  OnDestroy,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Subject } from 'rxjs';
import { debounceTime, takeUntil } from 'rxjs/operators';
import { MessageSearchStore } from '../../store/message-search.store';
import { MessageAuthorFilter, MessageSearchResult } from '../../models/message-search.model';
import { ViewToggleComponent } from '../../../../shared/components/view-toggle/view-toggle.component';
import { ViewOption } from '../../../../shared/components/view-toggle/view-toggle.model';
import { AvatarComponent } from '../../../workspace/components/avatar/avatar.component';
import { AvatarColor } from '../../../workspace/models/chat-view.model';
import { TextUtils } from '../../../../utils';

const QUERY_DEBOUNCE_MS = 300;

const AUTHOR_FILTER_OPTIONS: ViewOption[] = [
  { id: 'all', icon: '', label: 'Todos' },
  { id: 'me', icon: '', label: 'Mis mensajes' },
];

@Component({
  selector: 'app-message-search',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, ViewToggleComponent, AvatarComponent],
  templateUrl: './message-search.component.html',
  styleUrl: './message-search.component.scss',
  host: { class: 'message-search' },
})
export class MessageSearchComponent implements OnInit, OnDestroy {
  private readonly store = inject(MessageSearchStore);
  private readonly destroyed = new Subject<void>();
  private readonly queryChanges = new Subject<string>();

  @Output()
  readonly closed = new EventEmitter<void>();

  @Output()
  readonly resultClicked = new EventEmitter<{ messageId: string; conversationId: string }>();

  protected searchQuery = '';
  protected readonly authorOptions = AUTHOR_FILTER_OPTIONS;
  protected readonly AvatarColor = AvatarColor;

  protected readonly results = computed(() => this.store.results());
  protected readonly isLoading = computed(() => this.store.isLoading());
  protected readonly hasNext = computed(() => this.store.hasNext());
  protected readonly error = computed(() => this.store.error());
  protected readonly query = computed(() => this.store.query());
  protected readonly hasResults = computed(() => this.store.hasResults());
  protected readonly isEmpty = computed(() => this.store.isEmpty());
  protected readonly totalElements = computed(() => this.store.totalElements());
  protected readonly author = computed(() => this.store.author());
  protected readonly channelName = computed(() => this.store.activeChannelName());

  protected readonly highlight = (msg: MessageSearchResult): string => {
    const q = this.query().trim().toLowerCase();
    const body = TextUtils.truncate(msg.content, 200);
    if (!q) {
      return body;
    }
    const idx = body.toLowerCase().indexOf(q);
    if (idx === -1) {
      return body;
    }
    const before = Math.max(0, idx - 25);
    const after = Math.min(body.length, idx + q.length + 50);
    const prefix = before > 0 ? '…' : '';
    const suffix = after < body.length ? '…' : '';
    const slice = body.slice(before, after);
    return (
      prefix +
      slice.replace(
        new RegExp(`(${q.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')})`, 'gi'),
        '<strong>$1</strong>'
      ) +
      suffix
    );
  };

  protected readonly initialsOf = (userId: string): string => TextUtils.initialsOf(userId);

  protected readonly authorName = (msg: MessageSearchResult): string =>
    msg.authorName ?? `Autor ${msg.userId}`;

  protected readonly formatTime = (createdAt: string): string => {
    if (!createdAt) {
      return '';
    }
    return new Date(createdAt).toLocaleTimeString('es-AR', {
      hour: '2-digit',
      minute: '2-digit',
    });
  };

  protected readonly formatDate = (createdAt: string): string => {
    if (!createdAt) {
      return '';
    }
    return new Date(createdAt).toLocaleDateString('es-AR', {
      day: 'numeric',
      month: 'short',
      year: 'numeric',
    });
  };

  protected onResultClick(message: MessageSearchResult): void {
    this.resultClicked.emit({ messageId: message.id, conversationId: message.conversationId });
  }

  protected onQueryChange(value: string): void {
    this.searchQuery = value;
    this.queryChanges.next(value);
  }

  protected onAuthorChange(id: string): void {
    this.store.setAuthor(id as MessageAuthorFilter);
  }

  protected onClear(): void {
    this.store.clear();
  }

  protected onLoadMore(): void {
    void this.store.loadMore();
  }

  protected onClose(): void {
    this.closed.emit();
  }

  ngOnInit(): void {
    this.queryChanges
      .pipe(debounceTime(QUERY_DEBOUNCE_MS), takeUntil(this.destroyed))
      .subscribe(value => {
        this.store.setQuery(value);
        void this.store.search(0);
      });
  }

  ngOnDestroy(): void {
    this.destroyed.next();
    this.destroyed.complete();
  }
}
