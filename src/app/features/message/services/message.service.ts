import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { API_ENDPOINTS } from '../../../core/constants/api.endpoints';
import { LinkPreview } from '../models/link-preview.model';
import {
  BlockStatusDto,
  ConversationFileDto,
  ConversationResponseDto,
  CreateMessageRequest,
  MessageResponseDto,
  PinnedMessagesResponseDto,
  MessageType,
  ReactionAggregateDto,
  UnreadState,
  UnreadSummary,
  SummaryMode,
  ConversationReadState,
  ConversationUnreadCount,
  WorkspaceMemberDto,
} from '../models/message-dto.model';

@Injectable({
  providedIn: 'root',
})
export class MessageService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;

  getLinkPreviews(
    workspaceId: string,
    conversationId: string,
    messageId: string
  ): Observable<LinkPreview[]> {
    return this.http.get<LinkPreview[]>(
      `${this.buildConversationUrl(conversationId)}/${messageId}/link-previews`,
      {
        headers: this.buildHeaders(workspaceId),
      }
    );
  }

  private buildConversationUrl(conversationId: string): string {
    return `${this.baseUrl}/conversations/${conversationId}/messages`;
  }

  private buildHeaders(workspaceId: string): HttpHeaders {
    return new HttpHeaders({ 'X-Workspace-Id': workspaceId });
  }

  private buildConversationScopedUrl(template: string, conversationId: string): string {
    return this.baseUrl + template.replace('{conversationId}', conversationId);
  }

  getUnreadState(workspaceId: string, conversationId: string): Observable<UnreadState> {
    return this.http.get<UnreadState>(
      this.buildConversationScopedUrl(API_ENDPOINTS.CONVERSATIONS.UNREAD, conversationId),
      { headers: this.buildHeaders(workspaceId) }
    );
  }

  summarizeUnread(
    workspaceId: string,
    conversationId: string,
    mode: SummaryMode = 'BASIC'
  ): Observable<UnreadSummary> {
    return this.http.post<UnreadSummary>(
      this.buildConversationScopedUrl(API_ENDPOINTS.CONVERSATIONS.UNREAD_SUMMARY, conversationId),
      {},
      { headers: this.buildHeaders(workspaceId), params: { mode } }
    );
  }

  summarizeConversation(
    workspaceId: string,
    conversationId: string,
    mode: SummaryMode = 'BASIC'
  ): Observable<UnreadSummary> {
    return this.http.post<UnreadSummary>(
      this.buildConversationScopedUrl(API_ENDPOINTS.CONVERSATIONS.CONVERSATION_SUMMARY, conversationId),
      {},
      { headers: this.buildHeaders(workspaceId), params: { mode } }
    );
  }

  getUnreadCounts(workspaceId: string): Observable<ConversationUnreadCount[]> {
    return this.http.get<ConversationUnreadCount[]>(
      `${this.baseUrl}${API_ENDPOINTS.CONVERSATIONS.UNREAD_COUNTS}`,
      { headers: this.buildHeaders(workspaceId) }
    );
  }

  getReadState(workspaceId: string, conversationId: string): Observable<ConversationReadState> {
    return this.http.get<ConversationReadState>(
      this.buildConversationScopedUrl(API_ENDPOINTS.CONVERSATIONS.READ_STATE, conversationId),
      { headers: this.buildHeaders(workspaceId) }
    );
  }

  markConversationRead(workspaceId: string, conversationId: string): Observable<void> {
    return this.http.post<void>(
      this.buildConversationScopedUrl(API_ENDPOINTS.CONVERSATIONS.READ, conversationId),
      {},
      { headers: this.buildHeaders(workspaceId) }
    );
  }

  private buildFollowUrl(conversationId: string, threadId: string): string {
    return (
      this.baseUrl +
      API_ENDPOINTS.CONVERSATIONS.THREAD_FOLLOW.replace('{conversationId}', conversationId).replace(
        '{threadId}',
        threadId
      )
    );
  }

  private buildReactionsUrl(conversationId: string, messageId: string): string {
    return (
      this.baseUrl +
      API_ENDPOINTS.CONVERSATIONS.REACTIONS.replace('{conversationId}', conversationId).replace(
        '{messageId}',
        messageId
      )
    );
  }

  getConversationFiles(conversationId: string, limit = 50): Observable<ConversationFileDto[]> {
    return this.http.get<ConversationFileDto[]>(
      this.baseUrl +
        API_ENDPOINTS.CONVERSATIONS.CONVERSATION_FILES.replace('{conversationId}', conversationId),
      { params: new HttpParams().set('limit', String(limit)) }
    );
  }

  getMessages(
    workspaceId: string,
    conversationId: string,
    options: { before?: string; limit?: number } = {}
  ): Observable<MessageResponseDto[]> {
    let params = new HttpParams();
    if (options.before) {
      params = params.set('before', options.before);
    }
    if (options.limit) {
      params = params.set('limit', String(options.limit));
    }
    return this.http.get<MessageResponseDto[]>(this.buildConversationUrl(conversationId), {
      headers: this.buildHeaders(workspaceId),
      params,
    });
  }

  getPinnedMessages(
    workspaceId: string,
    channelId: string,
    page = 0
  ): Observable<PinnedMessagesResponseDto> {
    return this.http.get<PinnedMessagesResponseDto>(`${this.baseUrl}/channels/${channelId}/pins`, {
      headers: this.buildHeaders(workspaceId),
      params: new HttpParams().set('page', page).set('size', 20),
    });
  }

  setMessagePinned(
    workspaceId: string,
    messageId: string,
    pinned: boolean
  ): Observable<MessageResponseDto> {
    const url = `${this.baseUrl}/messages/${messageId}/pin`;
    const options = { headers: this.buildHeaders(workspaceId) };
    return pinned
      ? this.http.post<MessageResponseDto>(url, {}, options)
      : this.http.delete<MessageResponseDto>(url, options);
  }

  getMessageById(
    workspaceId: string,
    conversationId: string,
    messageId: string
  ): Observable<MessageResponseDto> {
    const path = API_ENDPOINTS.CONVERSATIONS.MESSAGE_BY_ID.replace(
      '{conversationId}',
      conversationId
    ).replace('{messageId}', messageId);
    return this.http.get<MessageResponseDto>(`${this.baseUrl}${path}`, {
      headers: this.buildHeaders(workspaceId),
    });
  }

  sendMessage(
    workspaceId: string,
    conversationId: string,
    content: string,
    fileItemIds: readonly string[] = []
  ): Observable<MessageResponseDto> {
    const body: CreateMessageRequest = {
      content,
      messageType: MessageType.Text,
      ...(fileItemIds.length ? { fileItemIds } : {}),
    };
    return this.http.post<MessageResponseDto>(this.buildConversationUrl(conversationId), body, {
      headers: this.buildHeaders(workspaceId),
    });
  }

  updateMessage(
    workspaceId: string,
    conversationId: string,
    messageId: string,
    content: string
  ): Observable<MessageResponseDto> {
    return this.http.patch<MessageResponseDto>(
      `${this.buildConversationUrl(conversationId)}/${messageId}`,
      { content },
      { headers: this.buildHeaders(workspaceId) }
    );
  }

  deleteMessage(
    workspaceId: string,
    conversationId: string,
    messageId: string
  ): Observable<MessageResponseDto> {
    return this.http.delete<MessageResponseDto>(
      `${this.buildConversationUrl(conversationId)}/${messageId}`,
      { headers: this.buildHeaders(workspaceId) }
    );
  }

  getMessageReplies(
    workspaceId: string,
    conversationId: string,
    messageId: string
  ): Observable<MessageResponseDto[]> {
    return this.http.get<MessageResponseDto[]>(
      `${this.buildConversationUrl(conversationId)}/${messageId}/replies`,
      { headers: this.buildHeaders(workspaceId) }
    );
  }

  sendReply(
    workspaceId: string,
    conversationId: string,
    messageId: string,
    content: string,
    fileItemIds: readonly string[] = []
  ): Observable<MessageResponseDto> {
    const body: CreateMessageRequest = {
      content,
      messageType: MessageType.Text,
      ...(fileItemIds.length ? { fileItemIds } : {}),
    };
    return this.http.post<MessageResponseDto>(
      `${this.buildConversationUrl(conversationId)}/${messageId}/replies`,
      body,
      { headers: this.buildHeaders(workspaceId) }
    );
  }

  getWorkspaceMembers(workspaceId: string): Observable<WorkspaceMemberDto[]> {
    return this.http.get<WorkspaceMemberDto[]>(
      `${this.baseUrl}/workspaces/${workspaceId}/members`,
      { headers: this.buildHeaders(workspaceId) }
    );
  }

  listDirectConversations(workspaceId: string): Observable<ConversationResponseDto[]> {
    return this.http.get<ConversationResponseDto[]>(
      `${this.baseUrl}${API_ENDPOINTS.CONVERSATIONS.DIRECT}`,
      { headers: this.buildHeaders(workspaceId) }
    );
  }

  openDirectConversation(
    workspaceId: string,
    targetUserId: string
  ): Observable<ConversationResponseDto> {
    const url = `${this.baseUrl}${API_ENDPOINTS.CONVERSATIONS.DIRECT_TARGET.replace(
      '{targetUserId}',
      targetUserId
    )}`;
    return this.http.post<ConversationResponseDto>(
      url,
      {},
      { headers: this.buildHeaders(workspaceId) }
    );
  }

  blockUser(workspaceId: string, userId: string): Observable<BlockStatusDto> {
    const url = `${this.baseUrl}${API_ENDPOINTS.CONVERSATIONS.BLOCK_BY_USER.replace(
      '{userId}',
      userId
    )}`;
    return this.http.post<BlockStatusDto>(url, {}, { headers: this.buildHeaders(workspaceId) });
  }

  unblockUser(workspaceId: string, userId: string): Observable<BlockStatusDto> {
    const url = `${this.baseUrl}${API_ENDPOINTS.CONVERSATIONS.BLOCK_BY_USER.replace(
      '{userId}',
      userId
    )}`;
    return this.http.delete<BlockStatusDto>(url, { headers: this.buildHeaders(workspaceId) });
  }

  isUserBlocked(workspaceId: string, userId: string): Observable<BlockStatusDto> {
    const url = `${this.baseUrl}${API_ENDPOINTS.CONVERSATIONS.BLOCK_BY_USER.replace(
      '{userId}',
      userId
    )}`;
    return this.http.get<BlockStatusDto>(url, { headers: this.buildHeaders(workspaceId) });
  }

  setDirectConversationPinned(
    workspaceId: string,
    conversationId: string,
    pinned: boolean
  ): Observable<ConversationResponseDto> {
    const url = `${this.baseUrl}${API_ENDPOINTS.CONVERSATIONS.DIRECT_PIN.replace(
      '{conversationId}',
      conversationId
    )}`;
    return pinned
      ? this.http.post<ConversationResponseDto>(
          url,
          {},
          { headers: this.buildHeaders(workspaceId) }
        )
      : this.http.delete<ConversationResponseDto>(url, { headers: this.buildHeaders(workspaceId) });
  }

  followThread(workspaceId: string, conversationId: string, threadId: string): Observable<void> {
    return this.http.post<void>(
      this.buildFollowUrl(conversationId, threadId),
      {},
      { headers: this.buildHeaders(workspaceId) }
    );
  }

  unfollowThread(workspaceId: string, conversationId: string, threadId: string): Observable<void> {
    return this.http.delete<void>(this.buildFollowUrl(conversationId, threadId), {
      headers: this.buildHeaders(workspaceId),
    });
  }

  isFollowing(
    workspaceId: string,
    conversationId: string,
    threadId: string
  ): Observable<{ following: boolean }> {
    return this.http.get<{ following: boolean }>(this.buildFollowUrl(conversationId, threadId), {
      headers: this.buildHeaders(workspaceId),
    });
  }

  addReaction(
    workspaceId: string,
    conversationId: string,
    messageId: string,
    emoji: string
  ): Observable<ReactionAggregateDto> {
    return this.http.post<ReactionAggregateDto>(
      this.buildReactionsUrl(conversationId, messageId),
      { emoji },
      { headers: this.buildHeaders(workspaceId) }
    );
  }

  removeReaction(
    workspaceId: string,
    conversationId: string,
    messageId: string,
    emoji: string
  ): Observable<void> {
    const url = `${this.buildReactionsUrl(conversationId, messageId)}/${encodeURIComponent(emoji)}`;
    return this.http.delete<void>(url, { headers: this.buildHeaders(workspaceId) });
  }

  listReactions(
    workspaceId: string,
    conversationId: string,
    messageId: string
  ): Observable<ReactionAggregateDto[]> {
    return this.http.get<ReactionAggregateDto[]>(
      this.buildReactionsUrl(conversationId, messageId),
      {
        headers: this.buildHeaders(workspaceId),
      }
    );
  }
}
