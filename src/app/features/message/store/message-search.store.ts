import { computed, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import { WorkspaceStore } from '../../workspace/store/workspace.store';
import { MessageStore } from './message.store';
import {
  MessageSearchService,
  SearchParams,
  DEFAULT_SEARCH_SIZE,
} from '../services/message-search.service';
import {
  MessageAuthorFilter,
  MessageSearchResult,
  MessageSearchPage,
} from '../models/message-search.model';

const FALLBACK_SEARCH_ERROR = 'Ocurrió un error inesperado.';

const MIN_QUERY_LENGTH = 2;
const MIN_QUERY_ERROR = 'Mínimo 2 caracteres';

const toSearchErrorMessage = (error: unknown): string => {
  if (error instanceof HttpErrorResponse) {
    return error.error?.message ?? error.message ?? FALLBACK_SEARCH_ERROR;
  }
  if (error instanceof Error) {
    return error.message || FALLBACK_SEARCH_ERROR;
  }
  return typeof error === 'string' && error.trim().length > 0 ? error : FALLBACK_SEARCH_ERROR;
};

export interface MessageSearchState {
  readonly query: string;
  readonly author: MessageAuthorFilter;
  readonly results: MessageSearchResult[];
  readonly totalElements: number;
  readonly isLoading: boolean;
  readonly hasNext: boolean;
  readonly error: string | null;
}

const initialMessageSearchState: MessageSearchState = {
  query: '',
  author: 'all',
  results: [],
  totalElements: 0,
  isLoading: false,
  hasNext: false,
  error: null,
};

export const MessageSearchStore = signalStore(
  { providedIn: 'root' },
  withState<MessageSearchState>(initialMessageSearchState),
  withComputed(store => {
    const messageStore = inject(MessageStore);
    return {
      hasResults: computed(() => store.results().length > 0),
      isEmpty: computed(
        () =>
          !store.isLoading() &&
          store.query().trim().length >= MIN_QUERY_LENGTH &&
          store.results().length === 0
      ),
      activeChannelName: computed(() => messageStore.activeChannelName()),
    };
  }),
  withMethods(
    (
      store,
      searchService = inject(MessageSearchService),
      workspaceStore = inject(WorkspaceStore),
      messageStore = inject(MessageStore)
    ) => {
      const workspaceId = (): string => workspaceStore.selectedWorkspace()?.id ?? '';

      const conversationId = (): string | null => messageStore.activeChannelId() ?? null;

      const runSearch = async (page: number): Promise<boolean> => {
        const wsId = workspaceId();
        const convId = conversationId();
        if (!wsId || !convId) {
          patchState(store, { error: 'No hay workspace ni conversación activa' });
          return false;
        }
        const trimmed = store.query().trim();
        if (trimmed.length === 0) {
          patchState(store, {
            results: [],
            totalElements: 0,
            hasNext: false,
            isLoading: false,
            error: null,
          });
          return false;
        }
        if (trimmed.length > 0 && trimmed.length < MIN_QUERY_LENGTH) {
          patchState(store, {
            results: [],
            totalElements: 0,
            hasNext: false,
            isLoading: false,
            error: MIN_QUERY_ERROR,
          });
          return false;
        }

        const params: SearchParams = {
          query: store.query(),
          author: store.author(),
          page,
          size: DEFAULT_SEARCH_SIZE,
        };

        patchState(store, { isLoading: true, error: null });
        try {
          const response = await firstValueFrom(searchService.search(wsId, convId, params));
          const content: MessageSearchResult[] = Array.isArray(response)
            ? (response as unknown as MessageSearchResult[])
            : response.content;
          const pageInfo: MessageSearchPage = Array.isArray(response)
            ? {
                content,
                totalElements: content.length,
                totalPages: 1,
                pageNumber: page,
                last: true,
              }
            : response;
          const isFirstPage = page === 0;
          patchState(store, {
            results: isFirstPage ? content : [...store.results(), ...content],
            totalElements: pageInfo.totalElements,
            hasNext: !pageInfo.last && content.length === DEFAULT_SEARCH_SIZE,
            isLoading: false,
            error: null,
          });
          return true;
        } catch (error) {
          patchState(store, { isLoading: false, error: toSearchErrorMessage(error) });
          return false;
        }
      };

      return {
        setQuery(query: string): void {
          patchState(store, { query, results: [], totalElements: 0, hasNext: false, error: null });
          const trimmed = query.trim();
          if (trimmed.length === 0) {
            patchState(store, { isLoading: false });
            return;
          }
          if (trimmed.length > 0 && trimmed.length < MIN_QUERY_LENGTH) {
            patchState(store, { isLoading: false, error: MIN_QUERY_ERROR });
            return;
          }
          void runSearch(0);
        },

        setAuthor(author: MessageAuthorFilter): void {
          const isSame = store.author() === author;
          if (isSame) {
            return;
          }
          patchState(store, { author, results: [], totalElements: 0, hasNext: false, error: null });
          const trimmed = store.query().trim();
          if (trimmed.length === 0) {
            return;
          }
          if (trimmed.length > 0 && trimmed.length < MIN_QUERY_LENGTH) {
            patchState(store, { isLoading: false, error: MIN_QUERY_ERROR });
            return;
          }
          void runSearch(0);
        },

        toggleAuthor(): void {
          const next: MessageAuthorFilter = store.author() === 'me' ? 'all' : 'me';
          patchState(store, {
            author: next,
            results: [],
            totalElements: 0,
            hasNext: false,
            error: null,
          });
          const trimmed = store.query().trim();
          if (trimmed.length === 0) {
            return;
          }
          if (trimmed.length > 0 && trimmed.length < MIN_QUERY_LENGTH) {
            patchState(store, { isLoading: false, error: MIN_QUERY_ERROR });
            return;
          }
          void runSearch(0);
        },

        clear(): void {
          patchState(store, initialMessageSearchState);
        },

        search(page = 0): Promise<boolean> {
          return runSearch(page);
        },

        loadMore(): Promise<boolean> {
          if (!store.hasNext() || store.isLoading()) {
            return Promise.resolve(false);
          }
          const nextPage = Math.floor(store.results().length / DEFAULT_SEARCH_SIZE);
          return runSearch(nextPage);
        },
      };
    }
  )
);
