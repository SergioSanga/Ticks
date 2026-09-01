import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Observable, forkJoin, of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { environment } from '../../../../environments/environment';
import { API_ENDPOINTS } from '../../../core/constants';
import { AuthStore } from '../../auth/store/auth.store';
import {
  AddMembersRequest,
  Channel,
  ChannelMember,
  ChannelVisibility,
  CreateChannelRequest,
  UpdateChannelRequest,
} from '../models/channel.model';

export interface WorkspaceMemberDto {
  readonly id: string;
  readonly userId: string;
  readonly username: string;
  readonly name: string;
  readonly roleName: string;
  readonly createdAt: string;
  readonly isActive: boolean;
}

interface BackendChannelDto {
  readonly id: string;
  readonly name: string;
  readonly description: string;
  readonly visibility: ChannelVisibility;
  readonly createdBy: string;
  readonly createdAt: string;
  readonly updatedAt: string;
  readonly favorite?: boolean;
}

@Injectable({
  providedIn: 'root',
})
export class ChannelsService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;
  private readonly authStore = inject(AuthStore);

  private buildUrl(path: string): string {
    return `${this.baseUrl}${path}`;
  }

  getChannelMembers(workspaceId: string, channelId: string): Observable<ChannelMember[]> {
    const url = this.buildUrl(`${API_ENDPOINTS.CHANNELS.MEMBERS}/${channelId}/members`);
    return this.http
      .get<ChannelMember[]>(url, { headers: this.buildHeaders(workspaceId) })
      .pipe(catchError(() => of([])));
  }

  getWorkspaceMembers(workspaceId: string): Observable<WorkspaceMemberDto[]> {
    const url = this.buildUrl(`${API_ENDPOINTS.WORKSPACES.ROOT}/${workspaceId}/members`);
    return this.http
      .get<WorkspaceMemberDto[]>(url, { headers: this.buildHeaders(workspaceId) })
      .pipe(catchError(() => of([])));
  }

  loadWithMembership(workspaceId: string): Observable<Channel[]> {
    return this.http
      .get<BackendChannelDto[]>(this.buildUrl(API_ENDPOINTS.CHANNELS.ROOT), {
        headers: this.buildHeaders(workspaceId),
      })
      .pipe(
        switchMap(dtos => {
          if (dtos.length === 0) {
            return of([]);
          }
          const membership$ = dtos.map(dto =>
            this.getChannelMembers(workspaceId, dto.id).pipe(map(members => ({ dto, members })))
          );
          return forkJoin(membership$);
        }),
        map(entries => entries.map(entry => this.toChannel(entry.dto, entry.members)))
      );
  }

  createChannel(workspaceId: string, request: CreateChannelRequest): Observable<Channel> {
    return this.http
      .post<BackendChannelDto>(this.buildUrl(API_ENDPOINTS.CHANNELS.ROOT), request, {
        headers: this.buildHeaders(workspaceId),
      })
      .pipe(map(dto => this.toChannel(dto)));
  }

  updateChannel(
    workspaceId: string,
    channelId: string,
    request: UpdateChannelRequest
  ): Observable<Channel> {
    return this.http
      .put<BackendChannelDto>(
        this.buildUrl(`${API_ENDPOINTS.CHANNELS.BY_ID}/${channelId}`),
        request,
        {
          headers: this.buildHeaders(workspaceId),
        }
      )
      .pipe(map(dto => this.toChannel(dto)));
  }

  deleteChannel(workspaceId: string, channelId: string): Observable<void> {
    return this.http.delete<void>(this.buildUrl(`${API_ENDPOINTS.CHANNELS.BY_ID}/${channelId}`), {
      headers: this.buildHeaders(workspaceId),
    });
  }

  joinChannel(workspaceId: string, channelId: string): Observable<Channel> {
    return this.http
      .post<BackendChannelDto>(
        this.buildUrl(`${API_ENDPOINTS.CHANNELS.JOIN}/${channelId}/join`),
        null,
        {
          headers: this.buildHeaders(workspaceId),
        }
      )
      .pipe(map(dto => this.toChannel(dto)));
  }

  leaveChannel(workspaceId: string, channelId: string): Observable<void> {
    return this.http.post<void>(
      this.buildUrl(`${API_ENDPOINTS.CHANNELS.LEAVE}/${channelId}/leave`),
      null,
      {
        headers: this.buildHeaders(workspaceId),
      }
    );
  }

  favoriteChannel(workspaceId: string, channelId: string): Observable<Channel> {
    return this.http
      .post<BackendChannelDto>(
        this.buildUrl(`${API_ENDPOINTS.CHANNELS.FAVORITE}/${channelId}/favorite`),
        null,
        {
          headers: this.buildHeaders(workspaceId),
        }
      )
      .pipe(map(dto => this.toChannel(dto)));
  }

  unfavoriteChannel(workspaceId: string, channelId: string): Observable<Channel> {
    return this.http
      .delete<BackendChannelDto>(
        this.buildUrl(`${API_ENDPOINTS.CHANNELS.FAVORITE}/${channelId}/favorite`),
        { headers: this.buildHeaders(workspaceId) }
      )
      .pipe(map(dto => this.toChannel(dto)));
  }

  addMembers(workspaceId: string, channelId: string, request: AddMembersRequest): Observable<void> {
    return this.http.post<void>(
      this.buildUrl(`${API_ENDPOINTS.CHANNELS.MEMBERS}/${channelId}/members`),
      request,
      { headers: this.buildHeaders(workspaceId) }
    );
  }

  private toChannel(dto: BackendChannelDto, members: ChannelMember[] = []): Channel {
    const currentUserId = this.authStore.user()?.id;
    return {
      id: dto.id,
      name: dto.name,
      description: dto.description ?? '',
      memberCount: members.length,
      isPrivate: dto.visibility === 'PRIVATE',
      isFavorite: dto.favorite ?? false,
      isJoined: !!currentUserId && members.some(member => member.userId === currentUserId),
      createdBy: dto.createdBy,
      createdAt: dto.createdAt,
      updatedAt: dto.updatedAt,
    };
  }

  private buildHeaders(workspaceId: string): HttpHeaders {
    return new HttpHeaders({
      'X-Workspace-Id': workspaceId,
    });
  }
}
