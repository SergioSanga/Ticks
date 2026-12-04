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

export type MessageSearchMode = 'classic' | 'ai';

export interface MessageSearchState {
  readonly channel: string;
  readonly from: string;
  readonly to: string;
  readonly query: string;
  readonly author: MessageAuthorFilter;
  readonly mode: MessageSearchMode;
  readonly results: MessageSearchResult[];
  readonly totalElements: number;
  readonly isLoading: boolean;
  readonly hasNext: boolean;
  readonly error: string | null;
}

const initialMessageSearchState: MessageSearchState = {
  channel: '',
  from: '',
  to: '',
  query: '',
  author: 'all',
  mode: 'classic',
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
      workspaceStore = inject(WorkspaceStore)
    ) => {
      const workspaceId = (): string => workspaceStore.selectedWorkspace()?.id ?? '';

      let requestId = 0;

      const runSearch = async (page: number): Promise<boolean> => {
        const currentRequest = ++requestId;
        const wsId = workspaceId();
        if (!wsId) {
          patchState(store, { error: 'No hay workspace activo', isLoading: false });
          return false;
        }
        const dates = [store.from(), store.to()].filter(Boolean);
        if (
          dates.some(
            date =>
              !/^\d{4}-\d{2}-\d{2}$/.test(date) ||
              Number.isNaN(Date.parse(date)) ||
              new Date(date).toISOString().slice(0, 10) !== date
          ) ||
          (store.from() && store.to() && store.from() > store.to())
        ) {
          patchState(store, { error: 'Selecciona un rango de fechas válido', isLoading: false });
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
          channel: store.channel(),
          from: store.from(),
          to: store.to(),
          page,
          size: DEFAULT_SEARCH_SIZE,
        };

        patchState(store, { isLoading: true, error: null });
        try {
          const response = await firstValueFrom(
            store.mode() === 'ai'
              ? searchService.searchAi(wsId, {
                  query: trimmed,
                  author: store.author(),
                  channel: store.channel() || undefined,
                  from: store.from() || undefined,
                  to: store.to() || undefined,
                })
              : searchService.search(wsId, params)
          );
          if (currentRequest !== requestId) return false;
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
          if (currentRequest !== requestId) return false;
          patchState(store, { isLoading: false, error: toSearchErrorMessage(error) });
          return false;
        }
      };

      return {
        setMode(mode: MessageSearchMode): void {
          if (store.mode() === mode) {
            return;
          }
          ++requestId;
          patchState(store, {
            mode,
            results: [],
            totalElements: 0,
            hasNext: false,
            isLoading: false,
            error: null,
          });
          if (store.query().trim().length > 0) {
            void runSearch(0);
          }
        },

        applyFilters(
          filters: Pick<MessageSearchState, 'query' | 'author' | 'channel' | 'from' | 'to'>
        ): void {
          if (
            store.query() === filters.query &&
            store.author() === filters.author &&
            store.channel() === filters.channel &&
            store.from() === filters.from &&
            store.to() === filters.to
          )
            return;
          patchState(store, {
            ...filters,
            results: [],
            totalElements: 0,
            hasNext: false,
            error: null,
          });
          void runSearch(0);
        },
        setQuery(query: string): void {
          ++requestId;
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
          ++requestId;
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
