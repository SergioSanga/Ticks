import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Observable, catchError, map, of, switchMap } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { API_ENDPOINTS } from '../../../core/constants/api.endpoints';
import { MessageService } from './message.service';
import { MessageResponseDto } from '../models/message-dto.model';
import {
  MessageAuthorFilter,
  MessageSearchResult,
  MessageSearchPage,
} from '../models/message-search.model';
import { AvatarColor } from '../../workspace/models/chat-view.model';
import { TextUtils } from '../../../utils';

export interface SearchParams {
  readonly query: string;
  readonly author: MessageAuthorFilter;
  readonly channel?: string;
  readonly from?: string;
  readonly to?: string;
  readonly page: number;
  readonly size: number;
}

export const DEFAULT_SEARCH_SIZE = 20;

const AUTHOR_COLORS: readonly AvatarColor[] = [
  AvatarColor.Blurple,
  AvatarColor.Green,
  AvatarColor.Amber,
  AvatarColor.Red,
];

const colorForUserId = (userId: string): AvatarColor => {
  let hash = 0;
  for (let i = 0; i < userId.length; i += 1) {
    hash = (hash * 31 + userId.charCodeAt(i)) | 0;
  }
  return AUTHOR_COLORS[Math.abs(hash) % AUTHOR_COLORS.length];
};

@Injectable({ providedIn: 'root' })
export class MessageSearchService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;
  private readonly messageService = inject(MessageService);

  search(workspaceId: string, params: SearchParams): Observable<MessageSearchPage> {
    const url = this.baseUrl + API_ENDPOINTS.CONVERSATIONS.WORKSPACE_SEARCH;

    const headers = new HttpHeaders({ 'X-Workspace-Id': workspaceId });
    let httpParams = new HttpParams()
      .set('page', String(params.page))
      .set('size', String(params.size));

    {
      const trimmed = params.query.trim();
      if (trimmed.length > 0) {
        httpParams = httpParams.set('q', trimmed).set('query', trimmed);
      }
    }

    if (params.author === 'me') {
      httpParams = httpParams.set('author', 'me');
    }
    if (params.channel) {
      httpParams = httpParams.set('channel', params.channel);
    }
    if (params.from) {
      httpParams = httpParams.set('from', params.from);
    }
    if (params.to) {
      httpParams = httpParams.set('to', params.to);
    }

    return this.http
      .get<MessageSearchPage | MessageResponseDto[]>(url, { headers, params: httpParams })
      .pipe(switchMap(page => this.enrichPage(workspaceId, page)));
  }

  private enrichPage(
    workspaceId: string,
    page: MessageSearchPage | MessageResponseDto[]
  ): Observable<MessageSearchPage> {
    const normalized: MessageSearchPage = Array.isArray(page)
      ? {
          content: page as MessageSearchResult[],
          totalElements: page.length,
          totalPages: 1,
          pageNumber: 0,
          last: true,
        }
      : page;
    return this.messageService.getWorkspaceMembers(workspaceId).pipe(
      map(members => {
        const memberMap = new Map(members.map(m => [m.userId, m]));
        return {
          ...normalized,
          content: normalized.content.map(dto => this.enrichResult(dto, memberMap)),
        };
      }),
      catchError(() => of(normalized))
    );
  }

  private enrichResult(
    dto: MessageResponseDto,
    memberMap: Map<string, { name?: string; username?: string }>
  ): MessageSearchResult {
    const member = memberMap.get(dto.userId);
    const rawName = member?.name || member?.username || '';
    const name = rawName.trim().length > 0 ? rawName.trim() : 'Usuario';
    return {
      ...dto,
      authorName: name,
      authorInitials: TextUtils.initialsOf(name),
      authorColor: colorForUserId(dto.userId),
    };
  }
}
