import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { API_ENDPOINTS } from '../../../core/constants/api.endpoints';
import { MessageResponseDto } from '../models/message-dto.model';
import { MessageAuthorFilter, MessageSearchPage } from '../models/message-search.model';

export interface SearchParams {
  readonly query: string;
  readonly author: MessageAuthorFilter;
  readonly from?: string;
  readonly to?: string;
  readonly page: number;
  readonly size: number;
}

export const DEFAULT_SEARCH_SIZE = 20;

@Injectable({ providedIn: 'root' })
export class MessageSearchService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;

  search(
    workspaceId: string,
    conversationId: string,
    params: SearchParams
  ): Observable<MessageSearchPage> {
    const url =
      this.baseUrl +
      API_ENDPOINTS.CONVERSATIONS.MESSAGES_SEARCH.replace('{conversationId}', conversationId);

    const headers = new HttpHeaders({ 'X-Workspace-Id': workspaceId });
    let httpParams = new HttpParams()
      .set('query', params.query)
      .set('page', String(params.page))
      .set('size', String(params.size));

    if (params.author === 'me') {
      httpParams = httpParams.set('author', 'me');
    }

    if (params.from) {
      httpParams = httpParams.set('from', params.from);
    }
    if (params.to) {
      httpParams = httpParams.set('to', params.to);
    }

    return this.http.get<MessageSearchPage>(url, { headers, params: httpParams });
  }

  getAuthorParam(author: MessageAuthorFilter): string {
    return author === 'me' ? 'me' : '';
  }

  mapToPage(dtos: MessageResponseDto[]): MessageSearchPage {
    // Backend returns a flat list inside an array; we wrap for UI pagination
    return {
      content: dtos,
      totalElements: dtos.length,
      totalPages: 1,
      pageNumber: 0,
      last: true,
    };
  }
}
