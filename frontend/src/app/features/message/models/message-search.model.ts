import { MessageResponseDto } from './message-dto.model';
import { AvatarColor } from '../../workspace/models/chat-view.model';

export type MessageAuthorFilter = 'all' | 'me';

export interface MessageSearchResult extends MessageResponseDto {
  authorName?: string;
  authorInitials?: string;
  authorColor?: AvatarColor;
}

export interface MessageSearchOptions {
  readonly workspaceId: string;
  readonly conversationId: string;
  readonly query: string;
  readonly author: MessageAuthorFilter;
  readonly from?: string;
  readonly to?: string;
  readonly page?: number;
  readonly size?: number;
}

export interface MessageSearchPage {
  readonly content: MessageSearchResult[];
  readonly totalElements: number;
  readonly totalPages: number;
  readonly pageNumber: number;
  readonly last: boolean;
}
