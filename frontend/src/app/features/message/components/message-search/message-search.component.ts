import {
  ChangeDetectionStrategy,
  AfterViewInit,
  Component,
  ElementRef,
  EventEmitter,
  Output,
  computed,
  inject,
  OnInit,
  OnDestroy,
  signal,
  viewChild,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { MessageStore } from '../../store/message.store';
import { Subject } from 'rxjs';
import { debounceTime, distinctUntilChanged, takeUntil } from 'rxjs/operators';
import { MessageSearchStore } from '../../store/message-search.store';
import { MessageSearchService } from '../../services/message-search.service';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { AiTextRevealComponent } from '../../../../shared/components/ai-text-reveal/ai-text-reveal.component';
import { firstValueFrom } from 'rxjs';
import { MessageAuthorFilter, MessageSearchResult } from '../../models/message-search.model';
import { AvatarComponent } from '../../../workspace/components/avatar/avatar.component';
import { AiIconComponent } from '../../../../shared/components/ai-icon/ai-icon.component';
import { AvatarColor } from '../../../workspace/models/chat-view.model';
import { TextUtils } from '../../../../utils';

const QUERY_DEBOUNCE_MS = 300;
const ANSWER_CONTEXT_SIZE = 12;

const AUTHOR_FILTER_OPTIONS: readonly { id: MessageAuthorFilter; label: string }[] = [
  { id: 'all', label: 'Todos' },
  { id: 'me', label: 'Míos' },
];

@Component({
  selector: 'app-message-search',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [FormsModule, AvatarComponent, AiIconComponent, AiTextRevealComponent],
  templateUrl: './message-search.component.html',
  styleUrl: './message-search.component.scss',
  host: { class: 'message-search' },
})
export class MessageSearchComponent implements OnInit, AfterViewInit, OnDestroy {
  private readonly store = inject(MessageSearchStore);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly messages = inject(MessageStore);
  private readonly searchService = inject(MessageSearchService);
  private readonly workspaceStore = inject(WorkspaceStore);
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
  protected readonly hasActiveFilters = computed(
    () => !!this.channel() || !!this.from() || !!this.to() || this.author() !== 'all'
  );
  protected readonly showIntro = computed(
    () => !this.query().trim() && !this.hasResults() && !this.isLoading() && !this.error()
  );
  private readonly searchInput = viewChild<ElementRef<HTMLInputElement>>('searchInput');
  protected readonly selectedId = signal<string | null>(null);
  protected readonly answer = signal<string | null>(null);
  protected readonly answerFor = signal<string | null>(null);
  protected readonly answerLoading = signal(false);
  protected readonly answerError = signal<string | null>(null);
  protected readonly canAnswer = computed(
    () => this.mode() === 'ai' && this.hasResults() && this.query().trim().length >= 2
  );
  protected readonly answerIsStale = computed(
    () => !!this.answerFor() && this.answerFor() !== this.query().trim()
  );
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
    this.selectedId.set(message.id);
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

  protected onClearQuery(): void {
    this.searchQuery = '';
    this.updateFilters({ query: '' });
    this.searchInput()?.nativeElement.focus();
  }

  protected async onAskAi(): Promise<void> {
    const workspaceId = this.workspaceStore.selectedWorkspace()?.id;
    const question = this.query().trim();
    if (!workspaceId || !this.canAnswer() || this.answerLoading()) return;
    const top = this.results().slice(0, ANSWER_CONTEXT_SIZE);
    const authors: Record<string, string> = {};
    top.forEach(message => {
      if (message.authorName) authors[message.userId] = message.authorName;
    });
    this.answerLoading.set(true);
    this.answerError.set(null);
    try {
      const response = await firstValueFrom(
        this.searchService.answerAi(
          workspaceId,
          question,
          top.map(message => message.id),
          authors
        )
      );
      this.answer.set(response.answer);
      this.answerFor.set(question);
    } catch (error) {
      const message = (error as { error?: { message?: string } })?.error?.message;
      this.answerError.set(message || 'No se pudo generar la respuesta. Intenta de nuevo.');
    } finally {
      this.answerLoading.set(false);
    }
  }

  protected onCloseAnswer(): void {
    this.answer.set(null);
    this.answerFor.set(null);
    this.answerError.set(null);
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

  ngAfterViewInit(): void {
    this.searchInput()?.nativeElement.focus();
  }

  ngOnDestroy(): void {
    this.store.clear();
    this.destroyed.next();
    this.destroyed.complete();
    this.queryChanges.complete();
  }
}
