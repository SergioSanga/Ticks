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
import { ActivatedRoute, Router } from '@angular/router';
import { MessageStore } from '../../store/message.store';
import { Subject } from 'rxjs';
import { debounceTime, distinctUntilChanged, takeUntil } from 'rxjs/operators';
import { MessageSearchStore } from '../../store/message-search.store';
import { MessageAuthorFilter, MessageSearchResult } from '../../models/message-search.model';
import { ViewToggleComponent } from '../../../../shared/components/view-toggle/view-toggle.component';
import { ViewOption } from '../../../../shared/components/view-toggle/view-toggle.model';
import { AvatarComponent } from '../../../workspace/components/avatar/avatar.component';
import { AiIconComponent } from '../../../../shared/components/ai-icon/ai-icon.component';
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
  imports: [FormsModule, ViewToggleComponent, AvatarComponent, AiIconComponent],
  templateUrl: './message-search.component.html',
  styleUrl: './message-search.component.scss',
  host: { class: 'message-search' },
})
export class MessageSearchComponent implements OnInit, OnDestroy {
  private readonly store = inject(MessageSearchStore);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly messages = inject(MessageStore);
  protected readonly channels = computed(() =>
    this.messages.channels().filter(channel => channel.isJoined)
  );
  protected readonly channel = this.store.channel;
  protected readonly from = this.store.from;
  protected readonly to = this.store.to;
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
  protected readonly mode = computed(() => this.store.mode());
  protected readonly hasResults = computed(() => this.store.hasResults());
  protected readonly isEmpty = computed(() => this.store.isEmpty());
  protected readonly totalElements = computed(() => this.store.totalElements());
  protected readonly author = computed(() => this.store.author());
  protected channelName(message: MessageSearchResult): string {
    return (
      this.messages.channels().find(channel => channel.id === message.conversationId)?.name ??
      'Conversación'
    );
  }

  protected onFilterChange(key: 'channel' | 'from' | 'to' | 'author', value: string): void {
    this.updateFilters({ [key]: value });
  }

  private updateFilters(
    changes: Partial<{
      query: string;
      channel: string;
      from: string;
      to: string;
      author: MessageAuthorFilter;
    }>
  ): void {
    const filters = {
      query: this.searchQuery,
      channel: this.channel(),
      from: this.from(),
      to: this.to(),
      author: this.author(),
      ...changes,
    };
    this.store.applyFilters(filters);
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: {
        q: filters.query || null,
        channel: filters.channel || null,
        from: filters.from || null,
        to: filters.to || null,
        author: filters.author === 'me' ? 'me' : null,
      },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }

  protected readonly highlight = (msg: MessageSearchResult): string => {
    const q = this.query().trim().toLowerCase();
    const escapedContent = TextUtils.escapeHtml(TextUtils.truncate(msg.content, 200));
    if (!q) {
      return escapedContent;
    }
    const escapedQuery = q.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
    const idx = escapedContent.toLowerCase().indexOf(q);
    if (idx === -1) {
      return escapedContent;
    }
    const before = Math.max(0, idx - 25);
    const after = Math.min(escapedContent.length, idx + q.length + 50);
    const prefix = before > 0 ? '…' : '';
    const suffix = after < escapedContent.length ? '…' : '';
    const slice = escapedContent.slice(before, after);
    return (
      prefix + slice.replace(new RegExp(`(${escapedQuery})`, 'gi'), '<strong>$1</strong>') + suffix
    );
  };

  protected readonly initialsOf = (userId: string): string => TextUtils.initialsOf(userId);

  protected readonly authorName = (msg: MessageSearchResult): string =>
    msg.authorName ?? `Autor ${msg.userId}`;

  protected readonly formatTime = (createdAt: string): string => {
    if (!createdAt) {
      return '';
    }
    const date = new Date(createdAt);
    if (Number.isNaN(date.getTime())) {
      return '';
    }
    return date.toLocaleTimeString('es-AR', {
      hour: '2-digit',
      minute: '2-digit',
    });
  };

  protected readonly formatDate = (createdAt: string): string => {
    if (!createdAt) {
      return '';
    }
    const date = new Date(createdAt);
    if (Number.isNaN(date.getTime())) {
      return '';
    }
    return date.toLocaleDateString('es-AR', {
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
    this.updateFilters({ author: id as MessageAuthorFilter });
  }

  protected toggleAi(): void {
    this.store.setMode(this.mode() === 'ai' ? 'classic' : 'ai');
  }

  protected onClear(): void {
    this.searchQuery = '';
    this.updateFilters({ query: '', channel: '', from: '', to: '', author: 'all' });
  }

  protected onLoadMore(): void {
    void this.store.loadMore();
  }

  protected onClose(): void {
    this.closed.emit();
  }

  ngOnInit(): void {
    this.route.queryParamMap.pipe(takeUntil(this.destroyed)).subscribe(params => {
      this.searchQuery = params.get('q') ?? '';
      this.store.applyFilters({
        query: this.searchQuery,
        channel: params.get('channel') ?? '',
        from: params.get('from') ?? '',
        to: params.get('to') ?? '',
        author: params.get('author') === 'me' ? 'me' : 'all',
      });
    });
    this.queryChanges
      .pipe(debounceTime(QUERY_DEBOUNCE_MS), distinctUntilChanged(), takeUntil(this.destroyed))
      .subscribe(value => {
        if (value === this.searchQuery) this.updateFilters({ query: value });
      });
  }

  ngOnDestroy(): void {
    this.store.clear();
    this.destroyed.next();
    this.destroyed.complete();
    this.queryChanges.complete();
  }
}
